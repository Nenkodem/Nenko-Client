package pl.nenko.client;

import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientRegistryLayer;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;
import net.minecraft.server.ServerLinks;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import com.mojang.authlib.GameProfile;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Toasts;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Odtwarzacz nagran .nrpl: udaje serwer, podajac zapisane pakiety do prawdziwego klienta przez sztuczne polaczenie
 * (EmbeddedChannel). Najpierw szybko przewija do poczatku klipu (buduje stan swiata), potem gra w czasie rzeczywistym.
 * Pakiety, ktore klient wysylalby do serwera, sa odrzucane.
 */
public final class ReplayPlayer {
    private record Frame(char phase, int time, byte[] data) {
    }

    private static final float[] SPEEDS = {0.25f, 0.5f, 1f, 2f, 4f};

    private static boolean loading;
    private static boolean playing;
    private static Connection connection;
    private static EmbeddedChannel channel;
    private static List<Frame> frames = new ArrayList<>();
    private static int index;
    private static long clipStart;
    private static long clipEnd;
    private static long[] pauses = new long[0];
    private static double clock;
    private static boolean paused;
    private static int speedIndex = 2;
    private static boolean firstPerson;
    private static boolean hasPositions;
    private static boolean modeApplied;
    private static double[] pos = new double[6];
    private static boolean shiftWas;
    private static boolean clickWas;
    private static boolean sawLevel;

    private ReplayPlayer() {
    }

    /** Czy kamera jest ustawiona na innego gracza niz ten, ktory nagrywal. */
    public static boolean spectatingOther() {
        Minecraft mc = Minecraft.getInstance();
        return playing && mc.player != null && mc.getCameraEntity() instanceof net.minecraft.world.entity.player.Player cam
                && cam != mc.player;
    }

    /** Obserwowany gracz (nie nagrywajacy) albo null. */
    public static net.minecraft.client.player.AbstractClientPlayer spectatedPlayer() {
        Minecraft mc = Minecraft.getInstance();
        return spectatingOther() && mc.getCameraEntity() instanceof net.minecraft.client.player.AbstractClientPlayer a ? a : null;
    }

    private static net.minecraft.world.item.ItemStack savedMain;
    private static net.minecraft.world.item.ItemStack savedOff;
    private static boolean handsSwapped;

    /** Reka na ekranie pokazuje przedmiot obserwowanego gracza (podmieniamy chwilowo przedmioty nagrywajacego). */
    private static void syncHands(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        if (spectatingOther()) {
            var cam = (net.minecraft.world.entity.player.Player) mc.getCameraEntity();
            if (!handsSwapped) {
                savedMain = mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND).copy();
                savedOff = mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND).copy();
                handsSwapped = true;
            }
            mc.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, cam.getMainHandItem().copy());
            mc.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, cam.getOffhandItem().copy());
            // machanie reka: kopiujemy stan zamachu obserwowanego gracza
            mc.player.swinging = cam.swinging;
            mc.player.swingingArm = cam.swingingArm;
            mc.player.swingTime = cam.swingTime;
            mc.player.attackAnim = cam.attackAnim;
            mc.player.oAttackAnim = cam.oAttackAnim;
        } else if (handsSwapped) {
            mc.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, savedMain);
            mc.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, savedOff);
            handsSwapped = false;
        }
    }

    public static boolean isPlaying() {
        return playing;
    }

    public static boolean isLoading() {
        return loading;
    }

    public static boolean owns(Connection c) {
        return c != null && c == connection;
    }

    public static boolean isPaused() {
        return paused;
    }

    public static float speed() {
        return SPEEDS[speedIndex];
    }

    public static boolean isFirstPerson() {
        return firstPerson;
    }

    public static boolean hasPositions() {
        return hasPositions;
    }

    // ---------- start ----------

    /** Wczytuje plik w tle i startuje odtwarzanie. Dziala tylko poza swiatem (np. z menu glownego). */
    public static void start(Path file) {
        Minecraft mc = Minecraft.getInstance();
        if (playing || loading) {
            return;
        }
        if (mc.level != null) {
            Toasts.push("Leave the world to watch a replay");
            return;
        }
        loading = true;
        mc.setScreen(new GenericMessageScreen(Component.literal("Loading replay...")));
        Thread thread = new Thread(() -> {
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)))) {
                byte[] magic = new byte[4];
                in.readFully(magic);
                int version = in.readInt();
                in.readUTF();
                in.readUTF();
                long start = in.readLong();
                long end = in.readLong();
                in.readLong();
                long[] pz = new long[0];
                if (version >= 2) {
                    int n = in.readInt();
                    pz = new long[n];
                    for (int i = 0; i < n; i++) {
                        pz[i] = in.readLong();
                    }
                }
                List<Frame> list = new ArrayList<>();
                boolean pos = false;
                try (DataInputStream gz = new DataInputStream(new BufferedInputStream(new GZIPInputStream(in, 1 << 16)))) {
                    while (true) {
                        int ph = gz.read();
                        if (ph < 0) {
                            break;
                        }
                        int t = gz.readInt();
                        int len = gz.readInt();
                        byte[] data = new byte[len];
                        gz.readFully(data);
                        list.add(new Frame((char) ph, t, data));
                        if (ph == 'L') {
                            pos = true;
                        }
                    }
                } catch (java.io.EOFException ignored) {
                    // koniec pliku
                }
                final long[] pauseData = pz;
                final boolean hasPos = pos;
                mc.execute(() -> begin(list, start, end, pauseData, hasPos));
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Replay: nie mozna wczytac nagrania", e);
                mc.execute(() -> {
                    loading = false;
                    Toasts.push("Replay: cannot read this file");
                    mc.setScreen(new TitleScreen());
                });
            }
        }, "nenko-replay-load");
        thread.setDaemon(true);
        thread.start();
    }

    private static void begin(List<Frame> list, long start, long end, long[] pz, boolean hasPos) {
        Minecraft mc = Minecraft.getInstance();
        try {
            frames = list;
            index = 0;
            clipStart = start;
            clipEnd = end;
            pauses = pz;
            clock = start;
            paused = false;
            speedIndex = 2;
            hasPositions = hasPos;
            firstPerson = hasPos;
            modeApplied = false;
            sawLevel = false;

            GameProfile profile = new GameProfile(mc.getUser().getProfileId(), mc.getUser().getName());
            Connection c = new Connection(PacketFlow.CLIENTBOUND);
            EmbeddedChannel ch = new EmbeddedChannel(new ChannelInitializer<Channel>() {
                @Override
                protected void initChannel(Channel channel) {
                    Connection.configureInMemoryPipeline(channel.pipeline(), PacketFlow.CLIENTBOUND);
                    c.configurePacketHandler(channel.pipeline());
                    // odpowiedzi klienta (np. Fabric API) nie ida nigdzie: polykamy wszystko, w tym zadania zmiany protokolu
                    channel.pipeline().addLast("nenko_sink", new io.netty.channel.ChannelOutboundHandlerAdapter() {
                        @Override
                        public void write(io.netty.channel.ChannelHandlerContext ctx, Object msg, io.netty.channel.ChannelPromise promise) {
                            // gubimy tylko pakiety i zadania zmiany kodera; zadania dekodera musza dojsc do "inbound_config"
                            if (msg instanceof net.minecraft.network.protocol.Packet
                                    || msg instanceof net.minecraft.network.UnconfiguredPipelineHandler.OutboundConfigurationTask) {
                                promise.setSuccess();
                                return;
                            }
                            ctx.write(msg, promise);
                        }
                    });
                }
            });
            connection = c;
            channel = ch;

            CommonListenerCookie cookie = new CommonListenerCookie(new LevelLoadTracker(), profile,
                    mc.getTelemetryManager().createWorldSessionManager(false, Duration.ZERO, null),
                    ClientRegistryLayer.createRegistryAccess().compositeAccess(), FeatureFlags.DEFAULT_FLAGS, null, null,
                    new TitleScreen(), new HashMap<>(), null, Map.of(), ServerLinks.EMPTY, new HashMap<>(), false);
            c.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, new ClientConfigurationPacketListenerImpl(mc, c, cookie));
            c.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
            playing = true;
        } catch (Throwable t) {
            NenkoClient.LOGGER.error("Replay: nie udalo sie wystartowac", t);
            cleanup();
            Toasts.push("Replay: failed to start");
            mc.setScreen(new TitleScreen());
        } finally {
            loading = false;
        }
    }

    // ---------- sterowanie ----------

    public static void togglePause() {
        paused = !paused;
    }

    public static void faster() {
        speedIndex = Math.min(SPEEDS.length - 1, speedIndex + 1);
    }

    public static void slower() {
        speedIndex = Math.max(0, speedIndex - 1);
    }

    public static void toggleCamera() {
        if (hasPositions) {
            firstPerson = !firstPerson;
            modeApplied = false;
        }
    }

    // ---------- tick ----------

    private static void drainOutbound() {
        Object o;
        while ((o = channel.readOutbound()) != null) {
            io.netty.util.ReferenceCountUtil.release(o);
        }
    }

    private static boolean inPlayPhase() {
        return connection.getPacketListener() instanceof ClientPacketListener;
    }

    private static void feed(Frame f) {
        if (f.phase() == 'L') {
            ByteBuffer b = ByteBuffer.wrap(f.data());
            pos[0] = b.getDouble();
            pos[1] = b.getDouble();
            pos[2] = b.getDouble();
            pos[3] = b.getFloat();
            pos[4] = b.getFloat();
            pos[5] = b.hasRemaining() ? b.get() : 0;
            return;
        }
        channel.writeInbound(Unpooled.wrappedBuffer(f.data()));
    }

    public static void tick(Minecraft mc) {
        if (!playing) {
            return;
        }
        try {
            if (mc.level != null) {
                sawLevel = true;
            }
            if (!connection.isConnected() || (sawLevel && mc.level == null)) {
                cleanup();
                return;
            }
            drainOutbound();
            logProgress();
            if (!inPlayPhase()) {
                // faza konfiguracji: podajemy pakiety az klient przejdzie do gry
                connection.tick();
                long deadline = System.nanoTime() + 30_000_000L;
                while (index < frames.size() && !inPlayPhase() && System.nanoTime() < deadline) {
                    feed(frames.get(index++));
                }
                return;
            }
            // przewijanie do poczatku klipu (w porcjach, zeby gra nie zamarzala)
            long deadline = System.nanoTime() + 42_000_000L;
            if (clock <= clipStart && index < frames.size() && frames.get(index).time() < clipStart) {
                while (index < frames.size() && frames.get(index).time() < clipStart && System.nanoTime() < deadline) {
                    feed(frames.get(index++));
                }
                return;
            }
            if (!paused) {
                clock += 50.0 * SPEEDS[speedIndex];
                for (int i = 0; i + 1 < pauses.length; i += 2) {
                    if (clock >= pauses[i] && clock < pauses[i + 1]) {
                        clock = pauses[i + 1];
                    }
                }
                if (clock > clipEnd) {
                    clock = clipEnd;
                }
            }
            while (index < frames.size() && frames.get(index).time() <= clock) {
                feed(frames.get(index++));
            }
            applyCamera(mc);
        } catch (Throwable t) {
            NenkoClient.LOGGER.error("Replay: blad odtwarzania", t);
            cleanup();
            Toasts.push("Replay stopped: error");
        }
    }

    private static long lastLog;

    private static void logProgress() {
        long now = System.currentTimeMillis();
        lastLog = now;
    }

    /** Krotki opis tego, co robi odtwarzacz (do ekranu ladowania i logu). */
    public static String status() {
        if (!playing || connection == null) {
            return "";
        }
        if (!inPlayPhase()) {
            return "Replay: loading world data";
        }
        boolean preparing = clock <= clipStart && index < frames.size() && frames.get(index).time() < clipStart;
        if (preparing) {
            return "Replay: preparing " + Math.round(100.0 * index / Math.max(1, frames.size())) + "%";
        }
        if (Minecraft.getInstance().player == null) {
            return "Replay: waiting for terrain";
        }
        return "Replay: playing";
    }

    /** Nakladka na dowolny ekran (np. ekran ladowania swiata), zeby bylo widac, ze odtwarzacz pracuje. */
    public static void renderStatus(GuiGraphics g) {
        if (true || (!playing && !loading)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        String text = loading ? "Replay: reading file" : status();
        if (text.isEmpty() || "Replay: playing".equals(text)) {
            return;
        }
        int w = mc.font.width(text) + 16;
        int x = (g.guiWidth() - w) / 2;
        g.fill(x, 6, x + w, 22, 0xCC0B0F0D);
        g.drawString(mc.font, text, x + 8, 10, 0xFFFFFFFF);
    }

    /** Lot swobodny: klik na gracza = patrzysz jego oczami (serca, pancerz, trzymany przedmiot), Shift = wyjscie. */
    private static void trackPlayers(Minecraft mc) {
        boolean shift = mc.options.keyShift.isDown();
        boolean click = mc.options.keyAttack.isDown();
        if (mc.getCameraEntity() != mc.player) {
            if (shift && !shiftWas) {
                mc.setCameraEntity(mc.player);
            }
        } else if (click && !clickWas && mc.level != null) {
            Vec3 from = mc.player.getEyePosition();
            Vec3 to = from.add(mc.player.getViewVector(1.0f).scale(96));
            net.minecraft.world.entity.player.Player best = null;
            double bestDist = Double.MAX_VALUE;
            for (net.minecraft.world.entity.player.Player other : mc.level.players()) {
                if (other == mc.player) {
                    continue;
                }
                var hit = other.getBoundingBox().inflate(0.3).clip(from, to);
                if (hit.isPresent()) {
                    double d = from.distanceToSqr(hit.get());
                    if (d < bestDist) {
                        bestDist = d;
                        best = other;
                    }
                }
            }
            if (best != null) {
                mc.setCameraEntity(best);
            }
        }
        shiftWas = shift;
        clickWas = click;
    }

    private static void applyCamera(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) {
            return;
        }
        if (!firstPerson && mc.screen == null) {
            trackPlayers(mc);
        } else if (mc.getCameraEntity() != mc.player) {
            mc.setCameraEntity(mc.player);
        }

        syncHands(mc);
        if (!modeApplied) {
            // w widoku gracza tryb Adventure: nie da sie niszczyc ani stawiac blokow
            mc.gameMode.setLocalMode(firstPerson ? GameType.ADVENTURE : GameType.SPECTATOR);
            modeApplied = true;
        }
        if (firstPerson) {
            var p = mc.player;
            p.noPhysics = true;
            p.setDeltaMovement(Vec3.ZERO);
            p.setPos(pos[0], pos[1], pos[2]);
            p.setYRot((float) pos[3]);
            p.setXRot((float) pos[4]);
            p.setYHeadRot((float) pos[3]);
            p.setYBodyRot((float) pos[3]);
            p.setShiftKeyDown(pos[5] != 0);
            // xo/zo to pozycja z poprzedniego ticku, wiec ruch nog liczy sie z faktycznego przesuniecia
            p.calculateEntityAnimation(false);
        }
    }

    private static void cleanup() {
        playing = false;
        loading = false;
        Minecraft mc = Minecraft.getInstance();
        try {
            if (channel != null) {
                channel.close();
            }
        } catch (Throwable ignored) {
            // brak
        }
        channel = null;
        connection = null;
        frames = new ArrayList<>();
        if (mc.level != null) {
            mc.disconnect(new TitleScreen(), false);
        }
    }

    // ---------- HUD ----------

    public static void renderHud(GuiGraphics g) {
        if (!playing || connection == null || !inPlayPhase()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        // widok innego gracza: serwer wysyla tylko trzymany przedmiot, wiec pokazujemy go na srodku hotbara
        if (mc.getCameraEntity() instanceof net.minecraft.world.entity.player.Player cam && cam != mc.player) {
            var held = cam.getMainHandItem();
            if (!held.isEmpty()) {
                int ix = g.guiWidth() / 2 - 88 + 20 * 4;
                int iy = g.guiHeight() - 19;
                g.renderItem(held, ix, iy);
                g.renderItemDecorations(mc.font, held, ix, iy);
            }
            var off = cam.getOffhandItem();
            if (!off.isEmpty()) {
                int ox = g.guiWidth() / 2 - 91 - 29 + 3;
                g.renderItem(off, ox, g.guiHeight() - 19);
                g.renderItemDecorations(mc.font, off, ox, g.guiHeight() - 19);
            }
        }
        int w = Math.min(g.guiWidth() - 40, 260);
        int x = (g.guiWidth() - w) / 2;
        int y = g.guiHeight() - 52;
        boolean preparing = clock <= clipStart && index < frames.size() && frames.get(index).time() < clipStart;
        double span = Math.max(1, clipEnd - clipStart);
        double progress = preparing ? (double) index / Math.max(1, frames.size()) : Math.min(1.0, (clock - clipStart) / span);
        String text;
        if (preparing) {
            text = "Preparing replay " + Math.round(progress * 100) + "%";
        } else {
            long sec = Math.max(0, (long) ((clock - clipStart) / 1000));
            long total = Math.max(0, (long) (span / 1000));
            text = String.format("%d:%02d / %d:%02d   %sx%s", sec / 60, sec % 60, total / 60, total % 60,
                    SPEEDS[speedIndex] == (int) SPEEDS[speedIndex] ? String.valueOf((int) SPEEDS[speedIndex])
                            : String.valueOf(SPEEDS[speedIndex]), paused ? "   PAUSED" : "");
        }
        g.fill(x, y, x + w, y + 16, 0xAA0B0F0D);
        g.fill(x, y + 14, x + (int) (w * progress), y + 16, 0xFF2ECC71);
        g.drawString(mc.font, text, x + 6, y + 3, 0xFFFFFFFF);
    }
}
