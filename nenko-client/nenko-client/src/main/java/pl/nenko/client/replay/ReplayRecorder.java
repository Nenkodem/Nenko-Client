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
 * byte faza ('C' konfiguracja, 'P' gra), int czas (ms od poczatku), int dlugosc, bajty pakietu (id + tresc).
 */
public final class ReplayRecorder {
    private static final Object LOCK = new Object();
    private static Connection active;
    private static DataOutputStream out;
    private static Path sessionFile;
    private static long startNanos;
    private static String address = "";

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
                Toasts.push("Replay recording started");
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
        synchronized (LOCK) {
            if (connection == active) {
                closeLocked(true);
            }
        }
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
                snapshot = dir().resolve("replay-snapshot.tmp");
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
        Thread thread = new Thread(() -> {
            String name = "clip-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".nrpl";
            Path target = dir().resolve("clips").resolve(name);
            try (OutputStream file = new BufferedOutputStream(Files.newOutputStream(target));
                 InputStream in = Files.newInputStream(snapshot)) {
                DataOutputStream header = new DataOutputStream(file);
                header.writeBytes("NRPL");
                header.writeInt(1);
                header.writeUTF(Minecraft.getInstance().getLaunchedVersion());
                header.writeUTF(addr);
                header.writeLong(clipStart);
                header.writeLong(durationMs);
                header.writeLong(System.currentTimeMillis());
                header.flush();
                try (GZIPOutputStream gz = new GZIPOutputStream(file, 1 << 16)) {
                    in.transferTo(gz);
                }
                Minecraft.getInstance().execute(() -> Toasts.push("Clip saved: " + name));
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: zapis klipu nie powiodl sie", e);
                Minecraft.getInstance().execute(() -> Toasts.push("Replay: saving failed"));
            } finally {
                try {
                    Files.deleteIfExists(snapshot);
                } catch (IOException ignored) {
                    // brak
                }
            }
        }, "nenko-replay-save");
        thread.setDaemon(true);
        thread.start();
    }
}
