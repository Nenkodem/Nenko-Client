package pl.nenko.client;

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
    private static boolean paused;
    private static long pauseStart;
    private static final java.util.List<Long> PAUSES = new java.util.ArrayList<>();
    /** Postep zapisu klipu 0..1 (-1 = nic sie nie zapisuje), pokazywany w rogu ekranu. */
    private static volatile float saveProgress = -1f;
    private static final AtomicInteger PENDING_COUNTER = new AtomicInteger();

    /** Zakonczone nagranie czekajace na decyzje (zapisz / usun). */
    public record Pending(Path file, long start, long end, String address, String name, long[] pauses) {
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
        if (!ReplayModule.active() || ReplayPlayer.owns(connection)) {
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
                resetRecording();
                mark = ReplayModule.autoStart() ? Long.valueOf(0L) : null;
                if (mark != null) {
                    Toasts.push(Lang.t("Replay recording started"));
                }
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
            long[] pauses = takePauses(end);
            closeLocked(start == null);
            if (start != null && sessionFile != null) {
                try {
                    Path target = dir().resolve("replay-pending-" + PENDING_COUNTER.incrementAndGet() + ".tmp");
                    Files.move(sessionFile, target, StandardCopyOption.REPLACE_EXISTING);
                    done = new Pending(target, start, end, address, defaultName(), pauses);
                } catch (IOException e) {
                    NenkoClient.LOGGER.warn("Replay: nie udalo sie zachowac nagrania", e);
                }
            }
            resetRecording();
        }
        if (done != null) {
            dispatch(done);
        }
    }

    private static void resetRecording() {
        mark = null;
        paused = false;
        PAUSES.clear();
    }

    /** Zamyka ewentualna otwarta pauze i zwraca przedzialy pauz (start, koniec, start, koniec...). */
    private static long[] takePauses(long now) {
        if (paused) {
            PAUSES.add(pauseStart);
            PAUSES.add(now);
        }
        long[] arr = new long[PAUSES.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = PAUSES.get(i);
        }
        return arr;
    }

    private static String defaultName() {
        return "replay-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
    }

    private static long nowMs() {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    /** Czy jest sesja, w ktorej mozna nagrywac (modul wlaczony przed wejsciem na serwer). */
    public static boolean isAvailable() {
        synchronized (LOCK) {
            return active != null && out != null;
        }
    }

    public static boolean isPaused() {
        synchronized (LOCK) {
            return active != null && mark != null && paused;
        }
    }

    /** Dlugosc nagrania w ms bez przerw (0, jesli nie nagrywa). */
    public static long recordedMs() {
        synchronized (LOCK) {
            if (active == null || mark == null) {
                return 0;
            }
            long end = paused ? pauseStart : nowMs();
            long skipped = 0;
            for (int i = 0; i + 1 < PAUSES.size(); i += 2) {
                skipped += PAUSES.get(i + 1) - PAUSES.get(i);
            }
            return Math.max(0, end - mark - skipped);
        }
    }

    public static void startRecording() {
        synchronized (LOCK) {
            if (active == null || out == null || mark != null) {
                return;
            }
            mark = nowMs();
            paused = false;
            PAUSES.clear();
        }
        Toasts.push(Lang.t("Replay recording started"));
    }

    /** Wstrzymuje / wznawia nagrywanie (przerwa nie wchodzi do klipu). */
    public static void togglePause() {
        synchronized (LOCK) {
            if (active == null || mark == null) {
                return;
            }
            if (paused) {
                PAUSES.add(pauseStart);
                PAUSES.add(nowMs());
                paused = false;
            } else {
                paused = true;
                pauseStart = nowMs();
            }
        }
        Toasts.push(isPaused() ? Lang.t("Replay recording paused") : Lang.t("Replay recording resumed"));
    }

    /** Konczy nagranie; pyta o zapis albo zapisuje/usuwa wg ustawienia. */
    public static void finishRecording() {
        Pending done = null;
        synchronized (LOCK) {
            if (active == null || out == null || mark == null) {
                return;
            }
            long now = nowMs();
            try {
                out.flush();
                Path target = dir().resolve("replay-pending-" + PENDING_COUNTER.incrementAndGet() + ".tmp");
                Files.copy(sessionFile, target, StandardCopyOption.REPLACE_EXISTING);
                done = new Pending(target, mark, now, address, defaultName(), takePauses(now));
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: nie udalo sie skopiowac sesji", e);
                Toasts.push(Lang.t("Replay: saving failed"));
            }
            resetRecording();
        }
        if (done != null) {
            dispatch(done);
        }
    }

    /** Porzuca biezace nagranie bez zapisu (sesja zostaje, mozna zaczac od nowa). */
    public static void deleteRecording() {
        synchronized (LOCK) {
            if (active == null || mark == null) {
                return;
            }
            resetRecording();
        }
        Toasts.push(Lang.t("Replay recording deleted"));
    }

    /** Klawisz: start, a przy kolejnym nacisnieciu koniec nagrania. */
    public static void toggleRecording() {
        if (!isAvailable()) {
            Toasts.push(Lang.t("Replay: not recording (join a server with the module on)"));
        } else if (isMarked()) {
            finishRecording();
        } else {
            startRecording();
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

    /** Wskaznik w rogu: czas nagrywania (REC / PAUSED) i postep zapisu klipu. */
    public static void renderHud(net.minecraft.client.gui.GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        String text = null;
        int color = 0xFFFF5555;
        if (isMarked()) {
            long sec = recordedMs() / 1000;
            text = (isPaused() ? Lang.t("PAUSED ") : "REC ") + String.format("%d:%02d", sec / 60, sec % 60);
            color = isPaused() ? 0xFFFFC832 : 0xFFFF5555;
        }
        float progress = saveProgress;
        if (text == null && progress < 0) {
            return;
        }
        int y = 4;
        int cx = graphics.guiWidth() / 2;
        if (text != null) {
            int w = mc.font.width(text) + 22;
            graphics.fill(cx - w / 2, y, cx + w / 2, y + 14, 0xAA0B0F0D);
            graphics.fill(cx - w / 2 + 6, y + 4, cx - w / 2 + 12, y + 10, color);
            graphics.drawString(mc.font, text, cx - w / 2 + 16, y + 3, 0xFFFFFFFF);
            y += 16;
        }
        if (progress >= 0) {
            String t = "Saving replay " + Math.round(progress * 100) + "%";
            int w = mc.font.width(t) + 12;
            graphics.fill(cx - w / 2, y, cx + w / 2, y + 14, 0xAA0B0F0D);
            graphics.fill(cx - w / 2, y + 12, cx - w / 2 + Math.round(w * progress), y + 14, 0xFF2ECC71);
            graphics.drawString(mc.font, t, cx - w / 2 + 6, y + 3, 0xFFFFFFFF);
        }
    }

    /** Wolane co tick klienta: pokazuje ekran zapisu i dopisuje pozycje lokalnego gracza. */
    public static void tick(Minecraft mc) {
        Pending p = pending;
        if (p != null && !(mc.screen instanceof SaveReplayScreen)
                && ((mc.level == null && mc.screen != null) || (mc.level != null && (mc.screen == null || mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen || mc.screen instanceof pl.nenko.client.gui.NenkoPauseMenu)))) {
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
                header.writeInt(2);
                header.writeUTF(Minecraft.getInstance().getLaunchedVersion());
                header.writeUTF(p.address());
                header.writeLong(p.start());
                header.writeLong(p.end());
                header.writeLong(System.currentTimeMillis());
                header.writeInt(p.pauses().length);
                for (long v : p.pauses()) {
                    header.writeLong(v);
                }
                header.flush();
                long total = Math.max(1, Files.size(p.file()));
                long done = 0;
                saveProgress = 0f;
                try (GZIPOutputStream gz = new GZIPOutputStream(file, 1 << 16)) {
                    byte[] buf = new byte[1 << 16];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        gz.write(buf, 0, n);
                        done += n;
                        saveProgress = Math.min(1f, (float) done / total);
                    }
                }
                Minecraft.getInstance().execute(() -> Toasts.push(Lang.t("Clip saved: ") + fileName));
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: zapis klipu nie powiodl sie", e);
                Minecraft.getInstance().execute(() -> Toasts.push(Lang.t("Replay: saving failed")));
            } finally {
                saveProgress = -1f;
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
                Toasts.push(Lang.t("Replay: not recording (join a server with the module on)"));
                return;
            }
            try {
                out.flush();
                snapshot = dir().resolve("replay-pending-" + PENDING_COUNTER.incrementAndGet() + ".tmp");
                Files.copy(sessionFile, snapshot, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: nie udalo sie skopiowac sesji", e);
                Toasts.push(Lang.t("Replay: saving failed"));
                return;
            }
            durationMs = (System.nanoTime() - startNanos) / 1_000_000L;
            addr = address;
        }
        final long clipStart = Math.max(0, durationMs - seconds * 1000L);
        writeClip(new Pending(snapshot, clipStart, durationMs, addr, defaultName(), new long[0]), defaultName());
    }
}
