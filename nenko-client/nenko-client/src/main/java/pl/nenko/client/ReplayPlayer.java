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
    private static float speedValue = 1f;
    private static boolean firstPerson;
    private static boolean hasPositions;
    private static boolean modeApplied;
    private static GameType appliedMode;
    private static double[] pos = new double[6];
    /** Czas (ms) ostatniej wczytanej pozycji i pozycja interpolowana do biezacego zegara (plynna kamera). */
    private static double curT = Double.NaN;
    private static final double[] ipos = new double[6];
    private static boolean shiftWas;
    private static boolean clickWas;
    private static boolean sawLevel;
    /** Cel przewijania (ms zegara nagrania); NaN = brak. Do przodu doganiamy pakietami, do tylu odbudowujemy swiat. */
    private static double seekTarget = Double.NaN;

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
        return speedValue;
    }

    public static boolean isFirstPerson() {
        return firstPerson;
    }

    /** Czas nagrania w ms od poczatku klipu. */
    public static double elapsedMs() {
        return Math.max(0, (Double.isNaN(seekTarget) ? clock : seekTarget) - clipStart);
    }

    public static double durationMs() {
        return Math.max(1, clipEnd - clipStart);
    }

    /** Czy trwa przygotowanie swiata (przewijanie do poczatku klipu albo do wybranego miejsca). */
    public static boolean isPreparing() {
        return playing && connection != null && (clock <= clipStart && index < frames.size() && frames.get(index).time() < clipStart
                || !Double.isNaN(seekTarget));
    }

    /** Przewija do miejsca danego ulamkiem dlugosci klipu (0..1). */
    public static void seekFraction(double fraction) {
        if (!playing || connection == null || !inPlayPhase()) {
            return;
        }
        double target = clipStart + Math.max(0, Math.min(1, fraction)) * (clipEnd - clipStart);
        if (target >= clock) {
            seekTarget = target;
        } else {
            restartAt(target);
        }
    }

    private static void restartAt(double target) {
        Minecraft mc = Minecraft.getInstance();
        List<Frame> list = frames;
        long s = clipStart;
        long e = clipEnd;
        long[] pz = pauses;
        boolean hp = hasPositions;
        boolean fp = firstPerson;
        boolean wasPaused = paused;
        float sp = speedValue;
        try {
            if (channel != null) {
                channel.close();
            }
        } catch (Throwable ignored) {
            // brak
        }
        channel = null;
        connection = null;
        playing = false;
        mc.disconnect(new GenericMessageScreen(Component.literal("Rewinding replay...")), false);
        begin(list, s, e, pz, hp);
        firstPerson = fp;
        paused = wasPaused;
        speedValue = sp;
        seekTarget = target;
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
                    Toasts.push(Lang.t("Replay: cannot read this file"));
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
            speedValue = 1f;
            hasPositions = hasPos;
            firstPerson = hasPos;
            modeApplied = false;
            flyCam = null;
            curT = Double.NaN;
            sawLevel = false;
            seekTarget = Double.NaN;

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

            CommonListenerCookie cookie = Compat.cookie(mc, profile);
            c.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, new ClientConfigurationPacketListenerImpl(mc, c, cookie));
            c.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
            playing = true;
        } catch (Throwable t) {
            NenkoClient.LOGGER.error("Replay: nie udalo sie wystartowac", t);
            cleanup();
            Toasts.push(Lang.t("Replay: failed to start"));
            mc.setScreen(new TitleScreen());
        } finally {
            loading = false;
        }
    }

    // ---------- sterowanie ----------

    public static void togglePause() {
        paused = !paused;
    }

    /** Predkosc odtwarzania 0.05x..4x (krok 0.05). */
    public static void setSpeed(float v) {
        speedValue = Math.max(0.05f, Math.min(4f, Math.round(v * 20f) / 20f));
    }

    // ---------- tick ----------

    /**
     * Wolane na poczatku ticku: w widoku gracza nic z klawiatury i myszki nie dociera do postaci
     * (bez kucania, bicia, chodzenia, zmiany slotu) - widzisz dokladnie to, co nagrane.
     */
    public static void lockInput(Minecraft mc) {
        if (!playing || !firstPerson || mc.player == null || connection == null || !inPlayPhase()) {
            return;
        }
        var o = mc.options;
        net.minecraft.client.KeyMapping[] keys = {o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift,
                o.keySprint, o.keyAttack, o.keyUse, o.keyPickItem, o.keyDrop, o.keySwapOffhand};
        for (net.minecraft.client.KeyMapping k : keys) {
            k.setDown(false);
            while (k.consumeClick()) {
                // wyrzucamy zalegle klikniecia
            }
        }
        for (net.minecraft.client.KeyMapping k : o.keyHotbarSlots) {
            k.setDown(false);
            while (k.consumeClick()) {
                // brak
            }
        }
    }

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
            recHave = false;
            if (b.remaining() >= 1 + 1 + 1 + 12 + 24 && b.get() == 100) {
                recFlags = b.get() & 0xFF;
                recStage = b.get();
                recDx = b.getInt();
                recDy = b.getInt();
                recDz = b.getInt();
                for (int i = 0; i < 6; i++) {
                    recItems[i] = b.getInt();
                }
                recPose = b.hasRemaining() ? b.get() : -1;
                recHasHit = b.remaining() >= 13 && b.get() == 1;
                if (b.remaining() >= 12) {
                    recHx = b.getInt();
                    recHy = b.getInt();
                    recHz = b.getInt();
                }
                recHave = true;
            }
            curT = f.time();
            return;
        }
        try {
            channel.writeInbound(Unpooled.wrappedBuffer(f.data()));
        } catch (RuntimeException e) {
            // pakiet, ktorego nie da sie odczytac albo obsluzyc, nie moze zatrzymac reszty (diagnostyka replaya)
            if (feedFails++ < 30) {
                NenkoClient.LOGGER.warn("Replay: blad odtwarzania pakietu (faza " + f.phase() + ", t=" + f.time() + ")", e);
            }
        }
    }

    private static int feedFails;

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
            if (!Double.isNaN(seekTarget)) {
                // przewijanie do przodu: podajemy pakiety az do celu (w porcjach)
                long seekDeadline = System.nanoTime() + 42_000_000L;
                while (index < frames.size() && frames.get(index).time() <= seekTarget && System.nanoTime() < seekDeadline) {
                    feed(frames.get(index++));
                }
                if (index >= frames.size() || frames.get(index).time() > seekTarget) {
                    clock = seekTarget;
                    seekTarget = Double.NaN;
                }
                applyCamera(mc);
                return;
            }
            if (!paused) {
                clock += 50.0 * speedValue;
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
            Toasts.push(Lang.t("Replay stopped: error"));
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

    private static boolean pickRequested;
    private static boolean invWas;

    /** Klik (bez przeciagania) na scenie: w locie swobodnym wybiera gracza, na ktorego patrzymy. */
    public static void requestPick() {
        pickRequested = true;
    }

    private static boolean consumePick() {
        boolean r = pickRequested;
        pickRequested = false;
        return r;
    }

    /** Ekran sterowania jest stale otwarty (wolny kursor), wiec klawisz ekwipunku sprawdzamy sami. */
    private static void inventoryKey(Minecraft mc, long handle) {
        boolean down = keyDown(handle, mc.options.keyInventory);
        if (down && !invWas && mc.screen instanceof pl.nenko.client.gui.ReplayControlsScreen && !awayFromRecorder() && mc.player != null) {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        }
        invWas = down;
    }

    /** Czy trzeba otworzyc ekran sterowania (kursor jest wolny przez caly replay). */
    public static boolean wantsControls(Minecraft mc) {
        return playing && !loading && connection != null && inPlayPhase() && mc.level != null && mc.player != null && mc.screen == null;
    }

    /** Lot swobodny: klik na gracza = patrzysz jego oczami (serca, pancerz, trzymany przedmiot), Shift = wyjscie. */
    private static void trackPlayers(Minecraft mc) {
        long handle = Compat.windowHandle(mc.getWindow());
        boolean shift = mc.options.keyShift.isDown()
                || org.lwjgl.glfw.GLFW.glfwGetKey(handle, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                || org.lwjgl.glfw.GLFW.glfwGetKey(handle, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        boolean click = consumePick();
        if (mc.getCameraEntity() != mc.player) {
            if (shift && !shiftWas) {
                mc.setCameraEntity(mc.player);
            }
        } else if (click && mc.level != null) {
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

    /** Osobna kamera widza (lot swobodny); nagrywajacy gracz zostaje w swiecie i jest widoczny. */
    private static net.minecraft.world.entity.Entity flyCam;

    /** Czy kamera widza leci swobodnie (mysz obraca ta kamera, nie nagrywajacego). */
    public static boolean isFlying() {
        Minecraft mc = Minecraft.getInstance();
        return playing && flyCam != null && mc.getCameraEntity() == flyCam;
    }

    /** Ruch myszki w locie swobodnym. */
    public static void flyTurn(double yaw, double pitch) {
        if (flyCam == null) {
            return;
        }
        flyCam.setYRot(flyCam.getYRot() + (float) yaw * 0.15f);
        flyCam.setXRot(Math.max(-90f, Math.min(90f, flyCam.getXRot() + (float) pitch * 0.15f)));
    }

    private static boolean keyDown(long handle, net.minecraft.client.KeyMapping k) {
        int code = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(k).getValue();
        return code > 0 && org.lwjgl.glfw.GLFW.glfwGetKey(handle, code) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
    }

    /**
     * Widok nagrywajacego: Shift wlacza osobna kamere (lot swobodny). W locie: WASD, Spacja w gore, Shift w dol,
     * klik na gracza (takze nagrywajacego) = patrzysz jego oczami, Shift z takiego widoku wraca do lotu.
     */
    private static void spectate(Minecraft mc) {
        long handle = Compat.windowHandle(mc.getWindow());
        boolean shift = org.lwjgl.glfw.GLFW.glfwGetKey(handle, org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS
                || org.lwjgl.glfw.GLFW.glfwGetKey(handle, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        boolean click = org.lwjgl.glfw.GLFW.glfwGetMouseButton(handle, org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
        if (mc.screen != null && !(mc.screen instanceof pl.nenko.client.gui.ReplayControlsScreen)) {
            shiftWas = shift;
            clickWas = click;
            return;
        }
        inventoryKey(mc, handle);
        net.minecraft.world.entity.Entity cam = mc.getCameraEntity();
        if (shift && !shiftWas && (flyCam == null || cam != flyCam)) {
            // Shift z widoku nagrywajacego (albo z widoku innego gracza) wlacza osobna kamere w tym miejscu
            startFly(mc, cam);
            flyShiftReady = false;
            cam = mc.getCameraEntity();
        }
        if (!shift) {
            flyShiftReady = true;
        }
        if (flyCam != null && cam == flyCam) {
            flyTick(mc, handle, consumePick(), shift && flyShiftReady);
        }
        shiftWas = shift;
        clickWas = click;
    }

    private static boolean flyShiftReady;

    private static void startFly(Minecraft mc, net.minecraft.world.entity.Entity from) {
        var p = from != null ? from : mc.player;
        var a = new net.minecraft.world.entity.Marker(net.minecraft.world.entity.EntityType.MARKER, mc.level);
        a.setPos(p.getX(), p.getEyeY() - a.getEyeHeight(), p.getZ());
        a.setYRot(p.getYRot());
        a.setXRot(p.getXRot());
        a.xo = a.getX();
        a.yo = a.getY();
        a.zo = a.getZ();
        a.yRotO = a.getYRot();
        a.xRotO = a.getXRot();
        flyCam = a;
        mc.setCameraEntity(a);
    }

    private static void flyTick(Minecraft mc, long handle, boolean clicked, boolean down) {
        var o = mc.options;
        var a = flyCam;
        double fwd = (keyDown(handle, o.keyUp) ? 1 : 0) - (keyDown(handle, o.keyDown) ? 1 : 0);
        double str = (keyDown(handle, o.keyLeft) ? 1 : 0) - (keyDown(handle, o.keyRight) ? 1 : 0);
        double vert = (keyDown(handle, o.keyJump) ? 1 : 0) - (down ? 1 : 0);
        double yaw = Math.toRadians(a.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        double speed = 0.5;
        a.xo = a.getX();
        a.yo = a.getY();
        a.zo = a.getZ();
        a.yRotO = a.getYRot();
        a.xRotO = a.getXRot();
        a.setPos(a.getX() + (-sin * fwd + cos * str) * speed, a.getY() + vert * speed, a.getZ() + (cos * fwd + sin * str) * speed);
        if (clicked && mc.level != null) {
            Vec3 from = a.getEyePosition();
            Vec3 to = from.add(a.getViewVector(1.0f).scale(96));
            net.minecraft.world.entity.player.Player best = null;
            double bestDist = Double.MAX_VALUE;
            for (net.minecraft.world.entity.player.Player other : mc.level.players()) {
                if (other == body) {
                    continue; // kopia nagrywajacego: celujemy w niego samego (mc.player stoi w tym samym miejscu)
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
    }

    /** Pozycja nagrywajacego w chwili "clock": miedzy ostatnia a nastepna zapisana (zamiast skokow co tick). */
    private static void interpPos() {
        System.arraycopy(pos, 0, ipos, 0, 6);
        if (Double.isNaN(curT)) {
            return;
        }
        Frame next = null;
        for (int i = index; i < frames.size() && i < index + 400; i++) {
            Frame f = frames.get(i);
            if (f.phase() == 'L') {
                next = f;
                break;
            }
        }
        if (next == null) {
            return;
        }
        double span = next.time() - curT;
        if (span <= 0 || span > 600) {
            return;
        }
        double t = Math.max(0, Math.min(1, (clock - curT) / span));
        ByteBuffer b = ByteBuffer.wrap(next.data());
        double nx = b.getDouble();
        double ny = b.getDouble();
        double nz = b.getDouble();
        float nyaw = b.getFloat();
        float npitch = b.getFloat();
        ipos[0] = pos[0] + (nx - pos[0]) * t;
        ipos[1] = pos[1] + (ny - pos[1]) * t;
        ipos[2] = pos[2] + (nz - pos[2]) * t;
        double dyaw = net.minecraft.util.Mth.wrapDegrees(nyaw - pos[3]);
        ipos[3] = pos[3] + dyaw * t;
        ipos[4] = pos[4] + (npitch - pos[4]) * t;
    }

    /** Kopia nagrywajacego widoczna w swiecie, gdy kamera nie jest nim (Minecraft nie rysuje lokalnego gracza z cudzej kamery). */
    private static net.minecraft.client.player.RemotePlayer body;

    /** Czy to kopia nagrywajacego (dostaje jego skorke i peleryne). */
    public static boolean isBody(Object e) {
        return e != null && e == body;
    }

    /** Czy to postac nagrywajacego (lokalny gracz albo jego kopia), ktorej stan bierzemy z nagrania. */
    public static boolean controlled(Object e) {
        return playing && recHave && e != null && (e == body || e == Minecraft.getInstance().player);
    }

    /** Czy nagrywajacy kucal w tej chwili (poza z nagrania). */
    public static boolean recordedCrouching() {
        return recPose == net.minecraft.world.entity.Pose.CROUCHING.ordinal();
    }

    private static boolean f5Was;

    /** Ekran sterowania jest stale otwarty, wiec F5 (zmiana widoku) sprawdzamy sami. */
    private static void perspectiveKey(Minecraft mc) {
        long handle = Compat.windowHandle(mc.getWindow());
        boolean down = keyDown(handle, mc.options.keyTogglePerspective);
        if (down && !f5Was && mc.screen instanceof pl.nenko.client.gui.ReplayControlsScreen) {
            mc.options.setCameraType(mc.options.getCameraType().cycle());
        }
        f5Was = down;
    }

    /** Czy kamera jest poza nagrywajacym (lot swobodny albo widok innego gracza) - jego okien i reki nie pokazujemy. */
    public static boolean awayFromRecorder() {
        Minecraft mc = Minecraft.getInstance();
        return playing && firstPerson && mc.player != null && mc.getCameraEntity() != null && mc.getCameraEntity() != mc.player;
    }

    /** Z ostatniej ramki lokalnej: flagi (1 zamach, 2 zamach lewa reka, 4 uzywanie przedmiotu, 8 lewa reka, 16 niszczenie bloku), etap niszczenia, pozycja bloku i przedmioty (reka, druga reka, glowa, tors, nogi, stopy). */
    private static boolean recHave;
    private static int recFlags;
    private static int recStage;
    private static int recPose = -1;
    private static boolean recHasHit;
    private static int recHx;
    private static int recHy;
    private static int recHz;

    // ---------- kontenery otwarte przez nagrywajacego ----------

    private record SavedContainer(int id, net.minecraft.world.inventory.MenuType<?> type, net.minecraft.network.chat.Component title,
                                  java.util.List<net.minecraft.world.item.ItemStack> items) {
    }

    private static final java.util.Map<Long, SavedContainer> containers = new java.util.HashMap<>();
    private static SavedContainer lastOpened;
    private static boolean openAllowed;

    public static boolean openAllowed() {
        return openAllowed;
    }

    /** Nagrywajacy otworzyl okno (skrzynke itp.): pamietamy je przy bloku pod jego celownikiem, zeby widz mogl je otworzyc. */
    public static void noteOpen(net.minecraft.network.protocol.game.ClientboundOpenScreenPacket pk) {
        if (openAllowed || !playing) {
            return;
        }
        SavedContainer sc = new SavedContainer(pk.getContainerId(), pk.getType(), pk.getTitle(), new java.util.ArrayList<>());
        lastOpened = sc;
        if (recHasHit) {
            containers.put(net.minecraft.core.BlockPos.asLong(recHx, recHy, recHz), sc);
        }
    }

    public static void noteContent(net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket pk) {
        SavedContainer sc = lastOpened;
        if (!openAllowed && playing && sc != null && sc.id() == pk.containerId()) {
            sc.items().clear();
            for (var st : pk.items()) {
                sc.items().add(st.copy());
            }
        }
    }

    public static void noteSlot(net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket pk) {
        SavedContainer sc = lastOpened;
        if (!openAllowed && playing && sc != null && sc.id() == pk.getContainerId() && pk.getSlot() >= 0 && pk.getSlot() < sc.items().size()) {
            sc.items().set(pk.getSlot(), pk.getItem().copy());
        }
    }

    /** Prawy klik widza na blok: jesli nagrywajacy otworzyl tam kontener, otwieramy go u widza z zawartoscia z nagrania. */
    public static boolean openRecordedContainer(Minecraft mc) {
        if (!playing || mc.level == null || mc.player == null || !(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult bhr)
                || bhr.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
            return false;
        }
        SavedContainer sc = containers.get(bhr.getBlockPos().asLong());
        if (sc == null || sc.items().isEmpty() || !(connection.getPacketListener() instanceof ClientPacketListener listener)) {
            return false;
        }
        int n = sc.items().size();
        net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items = net.minecraft.core.NonNullList.withSize(n, net.minecraft.world.item.ItemStack.EMPTY);
        for (int i = 0; i < n; i++) {
            // czesc kontenera z nagrania; ekwipunek gracza (ostatnie 36 miejsc) pusty poza trzymanym przedmiotem w pierwszym slocie
            items.set(i, i < n - 36 ? sc.items().get(i).copy() : net.minecraft.world.item.ItemStack.EMPTY);
        }
        if (n >= 9) {
            items.set(n - 9, mc.player.getMainHandItem().copy());
        }
        openAllowed = true;
        try {
            listener.handleOpenScreen(new net.minecraft.network.protocol.game.ClientboundOpenScreenPacket(sc.id(), sc.type(), sc.title()));
            listener.handleContainerContent(new net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket(sc.id(), 0, items, net.minecraft.world.item.ItemStack.EMPTY));
        } finally {
            openAllowed = false;
        }
        return true;
    }
    private static int recDx;
    private static int recDy;
    private static int recDz;
    private static final int[] recItems = new int[6];
    private static net.minecraft.core.BlockPos destroyShown;

    private static int bodyDataTick;

    private static void syncBody(Minecraft mc) {
        boolean want = playing && firstPerson && mc.level != null && mc.player != null
                && mc.getCameraEntity() != null && mc.getCameraEntity() != mc.player;
        if (!want) {
            removeBody();
            return;
        }
        if (body == null || body.level() != mc.level) {
            removeBody();
            var b = new net.minecraft.client.player.RemotePlayer(mc.level, mc.player.getGameProfile());
            // inne UUID bytu, zeby swiat go przyjal (skorka jest brana z profilu)
            b.setUUID(java.util.UUID.randomUUID());
            b.noPhysics = true;
            b.setPos(mc.player.getX(), mc.player.getY(), mc.player.getZ());
            b.setOldPosAndRot();
            try {
                b.getId();
            } catch (IllegalStateException noId) {
                // 26.x: id nie jest nadawane w konstruktorze - dajemy wlasne, nieuzywane przez serwer
                b.setId(0x3FF00000 + (int) (System.nanoTime() & 0xFFFF));
            }
            mc.level.addEntity(b);
            body = b;
        }
        var p = mc.player;
        body.setPos(p.getX(), p.getY(), p.getZ());
        body.setYRot(p.getYRot());
        body.setXRot(p.getXRot());
        body.setYHeadRot(p.getYHeadRot());
        body.setYBodyRot(p.yBodyRot);
        body.setShiftKeyDown(p.isShiftKeyDown());
        var nonDefault = p.getEntityData().getNonDefaultValues();
        if (nonDefault != null && bodyDataTick++ % 20 == 0) {
            // m.in. warstwy skorki (kurtka, rekawy, czapka), bez ktorych skin jest plaski
            body.getEntityData().assignValues(nonDefault);
        }
        applyMotion(body);
        for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
            net.minecraft.world.item.ItemStack st = p.getItemBySlot(slot);
            if (handsSwapped && slot == net.minecraft.world.entity.EquipmentSlot.MAINHAND) {
                st = savedMain;
            } else if (handsSwapped && slot == net.minecraft.world.entity.EquipmentSlot.OFFHAND) {
                st = savedOff;
            }
            body.setItemSlot(slot, st.copy());
        }
        body.calculateEntityAnimation(false);
    }

    private static final net.minecraft.world.entity.EquipmentSlot[] EQUIP = {
            net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.entity.EquipmentSlot.OFFHAND,
            net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET};

    /** Odtwarza to, czego serwer nagrywajacemu nie odsyla: trzymane przedmioty i zbroje, zamachy, uzywanie przedmiotu i niszczenie bloku. */
    private static void applyRecorded(Minecraft mc, net.minecraft.client.player.LocalPlayer p) {
        // w ekwipunku zostaje tylko trzymany przedmiot, zawsze w pierwszym slocie
        var inv = p.getInventory();
        ((pl.nenko.client.mixin.InventoryAccessor) inv).nenko$setSelected(0);
        for (int i = 1; i < 36; i++) {
            if (!inv.getItem(i).isEmpty()) {
                inv.setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < EQUIP.length; i++) {
            net.minecraft.world.item.Item item = net.minecraft.core.registries.BuiltInRegistries.ITEM.byId(recItems[i]);
            net.minecraft.world.item.ItemStack want = item == null ? net.minecraft.world.item.ItemStack.EMPTY : new net.minecraft.world.item.ItemStack(item);
            if (!net.minecraft.world.item.ItemStack.isSameItem(p.getItemBySlot(EQUIP[i]), want)) {
                p.setItemSlot(EQUIP[i], want);
            }
        }
        applyMotion(p);
        net.minecraft.core.BlockPos now = (recFlags & 16) != 0 && recStage >= 0 ? new net.minecraft.core.BlockPos(recDx, recDy, recDz) : null;
        if (destroyShown != null && !destroyShown.equals(now)) {
            mc.level.destroyBlockProgress(p.getId(), destroyShown, -1);
            destroyShown = null;
        }
        if (now != null) {
            mc.level.destroyBlockProgress(p.getId(), now, recStage);
            destroyShown = now;
        }
    }

    private static void swingAs(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.InteractionHand hand) {
        if (!e.swinging) {
            e.swing(hand);
        }
    }

    /** Zamach, uzywanie przedmiotu, bieg, plywanie, elytry i poza nagrywajacego przenoszone na postac (lokalna albo jej kopie). */
    private static void applyMotion(net.minecraft.world.entity.LivingEntity e) {
        if (!recHave) {
            return;
        }
        if ((recFlags & 1) != 0) {
            swingAs(e, (recFlags & 2) != 0 ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND);
        }
        net.minecraft.world.InteractionHand useHand = (recFlags & 8) != 0 ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND;
        if ((recFlags & 4) != 0) {
            if (!e.isUsingItem() && !e.getItemInHand(useHand).isEmpty()) {
                e.startUsingItem(useHand);
            }
        } else if (e.isUsingItem()) {
            e.stopUsingItem();
        }
        e.setSprinting((recFlags & 32) != 0);
        e.setSwimming((recFlags & 64) != 0);
        if (e instanceof net.minecraft.world.entity.player.Player pl2) {
            if ((recFlags & 128) != 0) {
                if (!pl2.isFallFlying()) {
                    pl2.startFallFlying();
                }
            } else if (pl2.isFallFlying()) {
                pl2.stopFallFlying();
            }
        }
        net.minecraft.world.entity.Pose[] poses = net.minecraft.world.entity.Pose.values();
        if (recPose >= 0 && recPose < poses.length) {
            e.setPose(poses[recPose]);
        }
    }

    private static void removeBody() {
        if (body != null) {
            body.discard();
            body = null;
        }
    }

    private static void applyCamera(Minecraft mc) {
        if (mc.player == null || mc.gameMode == null) {
            return;
        }
        if (firstPerson) {
            spectate(mc);
        } else if (mc.screen == null || mc.screen instanceof pl.nenko.client.gui.ReplayControlsScreen) {
            trackPlayers(mc);
        } else if (mc.getCameraEntity() != mc.player) {
            mc.setCameraEntity(mc.player);
        }

        syncHands(mc);
        // w widoku nagrywajacego tryb Adventure (nie da sie niszczyc ani stawiac blokow); w locie swobodnym spectator bez paskow zycia i poziomu
        GameType wantMode = firstPerson && !awayFromRecorder() ? GameType.ADVENTURE : GameType.SPECTATOR;
        if (!modeApplied || appliedMode != wantMode) {
            mc.gameMode.setLocalMode(wantMode);
            appliedMode = wantMode;
            modeApplied = true;
        }
        if (firstPerson) {
            var p = mc.player;
            interpPos();
            p.noPhysics = true;
            p.setDeltaMovement(Vec3.ZERO);
            p.setPos(ipos[0], ipos[1], ipos[2]);
            p.setYRot((float) ipos[3]);
            p.setXRot((float) ipos[4]);
            p.setYHeadRot((float) ipos[3]);
            p.setYBodyRot((float) ipos[3]);
            p.setShiftKeyDown(pos[5] != 0);
            p.setSprinting(false);
            if (recHave && !spectatingOther()) {
                applyRecorded(mc, p);
            }
            // xo/zo to pozycja z poprzedniego ticku, wiec ruch nog liczy sie z faktycznego przesuniecia
            p.calculateEntityAnimation(false);
        }
        syncBody(mc);
        perspectiveKey(mc);
    }

    private static void cleanup() {
        recHave = false;
        destroyShown = null;
        containers.clear();
        lastOpened = null;
        removeBody();
        flyCam = null;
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
        if (!(mc.screen instanceof pl.nenko.client.gui.ReplayControlsScreen)) {
            pl.nenko.client.gui.ReplayControlsScreen.drawBar(g, -1, -1, false, -1);
        }
    }
}
