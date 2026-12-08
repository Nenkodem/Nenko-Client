package pl.nenko.client.replay;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Toasts;
import pl.nenko.client.gui.SaveReplayScreen;
import pl.nenko.client.module.impl.ReplayModule;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;
import java.time.format.DateTimeFormatter;
import java.util.zip.GZIPOutputStream;

/**
 * Nagrywa pakiety serwera (faza konfiguracji i gry) do pliku sesji, jak ReplayMod.
 * Nagranie musi zaczac sie razem z polaczeniem (stan swiata buduje sie z pakietow od samego wejscia),
 * dlatego dziala tylko gdy modul byl wlaczony przed wejsciem na serwer.
 * Zapis klipu kopiuje sesje i zapamietuje, od ktorego momentu klip sie zaczyna;
 * wczesniejsza czesc sluzy odtwarzaczowi do zbudowania stanu swiata.
 *
 * Format klipu (.nrpl): "NRPL", int wersja, UTF wersja gry, UTF adres serwera, long start klipu (ms od poczatku sesji),
 * long dlugosc sesji (ms), long czas utworzenia (epoch ms), potem GZIP z ramkami:
 * byte faza ('C' konfiguracja, 'P' gra, 'L' pozycja lokalnego gracza), int czas (ms od poczatku), int dlugosc, bajty
 * (pakiet: id + tresc; 'L': x, y, z (double), yaw, pitch (float), byte sneak).
 */
public final class ReplayRecorder {
    private static final Object LOCK = new Object();
    private static Connection active;
    private static DataOutputStream out;
    private static Path sessionFile;
    private static long startNanos;
    private static String address = "";
    /** Poczatek nagrywanego klipu (ms od poczatku sesji); null = nagrywanie nie zostalo wystartowane. */
    private static Long mark;
    private static final AtomicInteger PENDING_COUNTER = new AtomicInteger();

    /** Zakonczone nagranie czekajace na decyzje (zapisz / usun). */
    public record Pending(Path file, long start, long end, String address, String name) {
    }

    private static volatile Pending pending;

    private ReplayRecorder() {
    }

    private static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("nenkoclient");
    }

    public static boolean isRecording() {
        synchronized (LOCK) {
            return active != null;
        }
    }

    /** Wolane przy zmianie protokolu przychodzacego polaczenia; start nagrywania z fazą konfiguracji. */
    public static void onInbound(Connection connection, ProtocolInfo<?> info) {
        if (info.flow() != PacketFlow.CLIENTBOUND || info.id() != ConnectionProtocol.CONFIGURATION) {
            return;
        }
        if (!ReplayModule.active()) {
            return;
        }
        synchronized (LOCK) {
            if (active != null) {
                closeLocked(true);
            }
            try {
                Files.createDirectories(dir().resolve("clips"));
                sessionFile = dir().resolve("replay-session.tmp");
                out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(sessionFile), 1 << 16));
                active = connection;
                startNanos = System.nanoTime();
                address = connection.getLoggableAddress(false);
                mark = ReplayModule.autoStart() ? Long.valueOf(0L) : null;
                Toasts.push(mark != null ? "Replay recording started" : "Replay is ready (press the record key to start)");
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: nie mozna zaczac nagrywania", e);
                active = null;
                out = null;
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void onPacket(Connection connection, ProtocolInfo<?> info, Packet<?> packet) {
        if (connection != active) {
            return;
        }
        char phase;
        if (info.id() == ConnectionProtocol.CONFIGURATION) {
            phase = 'C';
        } else if (info.id() == ConnectionProtocol.PLAY) {
            phase = 'P';
        } else {
            return;
        }
        ByteBuf buf = Unpooled.buffer();
        try {
            ((StreamCodec) info.codec()).encode(buf, packet);
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            synchronized (LOCK) {
                if (connection != active || out == null) {
                    return;
                }
                out.writeByte(phase);
                out.writeInt((int) ((System.nanoTime() - startNanos) / 1_000_000L));
                out.writeInt(data.length);
                out.write(data);
            }
        } catch (Exception e) {
            // pojedynczy nieudany pakiet pomijamy
        } finally {
            buf.release();
        }
    }

    public static void onClosed(Connection connection) {
        Pending done = null;
        synchronized (LOCK) {
            if (connection != active) {
                return;
            }
            long end = (System.nanoTime() - startNanos) / 1_000_000L;
            Long start = mark;
            closeLocked(start == null);
            if (start != null && sessionFile != null) {
                try {
                    Path target = dir().resolve("replay-pending-" + PENDING_COUNTER.incrementAndGet() + ".tmp");
                    Files.move(sessionFile, target, StandardCopyOption.REPLACE_EXISTING);
                    done = new Pending(target, start, end, address, defaultName());
                } catch (IOException e) {
                    NenkoClient.LOGGER.warn("Replay: nie udalo sie zachowac nagrania", e);
                }
            }
            mark = null;
        }
        if (done != null) {
            dispatch(done);
        }
    }

    private static String defaultName() {
        return "replay-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    }

    /** Klawisz start/stop nagrywania: pierwszy start znacznika, drugi konczy i pyta/zapisuje (wg ustawien). */
    public static void toggleRecording() {
        Pending done = null;
        synchronized (LOCK) {
            if (active == null || out == null) {
                Toasts.push("Replay: not recording (join a server with the module on)");
                return;
            }
            long now = (System.nanoTime() - startNanos) / 1_000_000L;
            if (mark == null) {
                mark = now;
                Toasts.push("Replay recording started");
                return;
            }
            try {
                out.flush();
                Path target = dir().resolve("replay-pending-" + PENDING_COUNTER.incrementAndGet() + ".tmp");
                Files.copy(sessionFile, target, StandardCopyOption.REPLACE_EXISTING);
                done = new Pending(target, mark, now, address, defaultName());
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: nie udalo sie skopiowac sesji", e);
                Toasts.push("Replay: saving failed");
            }
            mark = null;
        }
        if (done != null) {
            dispatch(done);
        }
    }

    public static boolean isMarked() {
        synchronized (LOCK) {
            return active != null && mark != null;
        }
    }

    private static void dispatch(Pending p) {
        switch (ReplayModule.leaveMode()) {
            case 1 -> writeClip(p, p.name());
            case 2 -> deleteQuietly(p.file());
            default -> {
                Pending old = pending;
                pending = p;
                if (old != null) {
                    writeClip(old, old.name());
                }
            }
        }
    }

    private static void deleteQuietly(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // brak
        }
    }

    /** Wolane co tick klienta: pokazuje ekran zapisu i dopisuje pozycje lokalnego gracza. */
    public static void tick(Minecraft mc) {
        Pending p = pending;
        if (p != null && !(mc.screen instanceof SaveReplayScreen)
                && ((mc.level == null && mc.screen != null) || (mc.level != null && mc.screen == null))) {
            mc.setScreen(new SaveReplayScreen(p, mc.screen));
        }
        if (active != null && mc.player != null && mc.level != null) {
            synchronized (LOCK) {
                if (active == null || out == null) {
                    return;
                }
                try {
                    out.writeByte('L');
                    out.writeInt((int) ((System.nanoTime() - startNanos) / 1_000_000L));
                    out.writeInt(33);
                    out.writeDouble(mc.player.getX());
                    out.writeDouble(mc.player.getY());
                    out.writeDouble(mc.player.getZ());
                    out.writeFloat(mc.player.getYRot());
                    out.writeFloat(mc.player.getXRot());
                    out.writeByte(mc.player.isShiftKeyDown() ? 1 : 0);
                } catch (IOException ignored) {
                    // brak
                }
            }
        }
    }

    /** Ekran zapisu zakonczyl sie: save = true zapisuje pod nazwa name, false usuwa nagranie. */
    public static void resolvePending(Pending p, boolean save, String name) {
        if (pending == p) {
            pending = null;
        }
        if (save) {
            writeClip(p, name);
        } else {
            deleteQuietly(p.file());
        }
    }

    private static String cleanName(String name) {
        String n = name.trim().replaceAll("[^A-Za-z0-9 _.-]", "_");
        return n.isEmpty() ? defaultName() : n;
    }

    /** Pakuje nagranie (naglowek + GZIP ramek) do clips/<name>.nrpl i usuwa plik tymczasowy; dziala w tle. */
    private static void writeClip(Pending p, String name) {
        Thread thread = new Thread(() -> {
            String fileName = cleanName(name) + ".nrpl";
            Path target = dir().resolve("clips").resolve(fileName);
            try (OutputStream file = new BufferedOutputStream(Files.newOutputStream(target));
                 InputStream in = Files.newInputStream(p.file())) {
                DataOutputStream header = new DataOutputStream(file);
                header.writeBytes("NRPL");
                header.writeInt(1);
                header.writeUTF(Minecraft.getInstance().getLaunchedVersion());
                header.writeUTF(p.address());
                header.writeLong(p.start());
                header.writeLong(p.end());
                header.writeLong(System.currentTimeMillis());
                header.flush();
                try (GZIPOutputStream gz = new GZIPOutputStream(file, 1 << 16)) {
                    in.transferTo(gz);
                }
                Minecraft.getInstance().execute(() -> Toasts.push("Clip saved: " + fileName));
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: zapis klipu nie powiodl sie", e);
                Minecraft.getInstance().execute(() -> Toasts.push("Replay: saving failed"));
            } finally {
                deleteQuietly(p.file());
            }
        }, "nenko-replay-save");
        thread.setDaemon(true);
        thread.start();
    }

    public static void stop() {
        synchronized (LOCK) {
            if (active != null) {
                closeLocked(true);
            }
        }
    }

    private static void closeLocked(boolean deleteFile) {
        try {
            if (out != null) {
                out.close();
            }
        } catch (IOException ignored) {
            // brak
        }
        if (deleteFile && sessionFile != null) {
            try {
                Files.deleteIfExists(sessionFile);
            } catch (IOException ignored) {
                // brak
            }
        }
        out = null;
        active = null;
    }

    /** Zapisuje klip z ostatnich seconds sekund (kopia sesji + znacznik startu); dziala w tle. */
    public static void saveClip(int seconds) {
        final Path snapshot;
        final long durationMs;
        final String addr;
        synchronized (LOCK) {
            if (active == null || out == null) {
                Toasts.push("Replay: not recording (join a server with the module on)");
                return;
            }
            try {
                out.flush();
                snapshot = dir().resolve("replay-pending-" + PENDING_COUNTER.incrementAndGet() + ".tmp");
                Files.copy(sessionFile, snapshot, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: nie udalo sie skopiowac sesji", e);
                Toasts.push("Replay: saving failed");
                return;
            }
            durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            addr = address;
        }
        final long clipStart = Math.max(0, durationMs - seconds * 1000L);
        writeClip(new Pending(snapshot, clipStart, durationMs, addr, defaultName()), defaultName());
    }
}
