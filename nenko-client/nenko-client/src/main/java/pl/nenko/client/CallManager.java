package pl.nenko.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.TargetDataLine;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Rozmowy glosowe (VC) i wideo (FaceTime) miedzy znajomymi. Sygnalizacja i dane ida przez WebSocket do Workera
 * (/call/ws), ktory przekazuje je rozmowcy. Dzwiek: 16 kHz mono, kompresja mu-law (ramka 20 ms). Obraz: JPEG ok. 8 kl./s.
 * Wszystko dziala tylko przy wlaczonych "Online features".
 */
public final class CallManager {
    public enum State { IDLE, OUTGOING, INCOMING, ACTIVE }

    private static final String WS = "wss://nenko-api.nenkodem.workers.dev/call/ws?token=";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final AudioFormat FORMAT = new AudioFormat(16000f, 16, 1, true, false);
    private static final int FRAME_BYTES = 1280; // 40 ms (mniej wiadomosci do przekaznika = mniej zuzytych punktow)
    private static final long RING_TIMEOUT_MS = 30_000;
    private static final long VIDEO_EVERY_MS = 83;
    private static final int VIDEO_W = 640;
    private static final Identifier REMOTE_ID = Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID, "call/remote");

    private static volatile State state = State.IDLE;
    private static volatile String peerUuid = "";
    private static volatile String peerName = "";
    private static volatile boolean video;
    private static volatile boolean muted;
    private static volatile boolean remoteSelfie = true;
    private static volatile boolean peerLocal;
    private static volatile boolean pttHeld;
    private static volatile boolean deafened;
    private static volatile boolean cameraOff;
    private static volatile boolean silent;
    private static volatile int peerFlags;
    private static boolean mutedBeforeDeafen;
    private static int lastFlagsSent = -1;
    private static boolean lastSvcMuted;
    private static boolean lastSvcDisabled;
    private static boolean lastOurMuted;
    private static boolean lastOurDeaf;
    private static long lastActive;
    private static double lastX;
    private static double lastY;
    private static double lastZ;
    private static float lastYaw;
    private static float lastPitch;
    private static final long IDLE_FREEZE_MS = 60_000;
    private static volatile int budgetLevel;
    /** Po dziennym limicie: rozmowa tylko na tym samym serwerze, bez przesylania glosu i wideo. */
    private static volatile boolean pictureOnly;
    private static long lastInviteAt;
    private static long lastSync;
    private static int lastSelfieSent = -1;
    private static int lastLocalSent = -1;
    private static volatile long stateSince;
    private static boolean minimized;

    private static volatile WebSocket socket;
    /** Wysylanie: jeden watek (WebSocket pozwala na jedna wysylke naraz); dzwiek i sygnalizacja maja pierwszenstwo, obraz to tylko najnowsza klatka. */
    private static final LinkedBlockingQueue<Object> OUT = new LinkedBlockingQueue<>();
    private static final java.util.concurrent.atomic.AtomicReference<byte[]> VIDEO_OUT = new java.util.concurrent.atomic.AtomicReference<>();
    private static Thread senderThread;
    private static volatile long audioInAt;
    private static volatile long audioOutAt;
    private static long lastConnect;
    private static long lastPing;
    private static boolean connecting;

    private static final StringBuilder TEXT = new StringBuilder();
    private static ByteArrayOutputStream binary = new ByteArrayOutputStream();

    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "nenko-call-work");
        t.setDaemon(true);
        return t;
    });

    // audio
    private static volatile boolean audioRunning;
    private static TargetDataLine mic;
    private static SourceDataLine speaker;
    private static final LinkedBlockingQueue<byte[]> PLAY = new LinkedBlockingQueue<>();

    // wideo
    private static long lastVideo;
    private static volatile boolean capturing;
    private static DynamicTexture remoteTexture;
    private static volatile int remoteW;
    private static volatile int remoteH;
    private static volatile boolean hasRemote;
    private static CameraType savedCamera;

    private CallManager() {
    }

    // ---------- stan ----------

    public static State state() {
        return state;
    }

    public static String peerName() {
        return peerName;
    }

    public static boolean isVideo() {
        return video;
    }

    public static boolean isMuted() {
        return muted;
    }

    public static boolean isMinimized() {
        return minimized;
    }

    public static void toggleMinimized() {
        minimized = !minimized;
    }

    /** Co klatke: czy trzymasz klawisz push-to-talk (GLFW wolno pytac tylko z glownego watku). */
    public static void pollInput() {
        // myszka okienka rozmowy co klatke (co tick gubiloby krotkie klikniecia)
        pl.nenko.client.gui.CallUi.tick(Minecraft.getInstance());
        if (!ClientSettings.pushToTalk || state != State.ACTIVE) {
            pttHeld = false;
            return;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            var key = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(NenkoClient.CALL_PTT_KEY);
            long handle = Compat.windowHandle(mc.getWindow());
            int code = key.getValue();
            if (key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE) {
                pttHeld = org.lwjgl.glfw.GLFW.glfwGetMouseButton(handle, code) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            } else if (key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM) {
                pttHeld = org.lwjgl.glfw.GLFW.glfwGetKey(handle, code) == org.lwjgl.glfw.GLFW.GLFW_PRESS;
            } else {
                pttHeld = false;
            }
            pttHeld = pttHeld && KeyCombos.held(NenkoClient.CALL_PTT_KEY);
        } catch (Throwable t) {
            pttHeld = false;
        }
    }

    public static void toggleMute() {
        muted = !muted;
        if (!muted && deafened) {
            deafened = false;
        }
    }

    /** Wyciszenie calej rozmowy (nie slychac rozmowcy, Twoj mikrofon tez nie nadaje), jak "deafen" w SVC/Discordzie. */
    public static void toggleDeafen() {
        if (!deafened) {
            mutedBeforeDeafen = muted;
            deafened = true;
            muted = true;
        } else {
            deafened = false;
            muted = mutedBeforeDeafen;
            PLAY.clear();
        }
    }

    public static void toggleCamera() {
        cameraOff = !cameraOff;
    }

    public static boolean isDeafened() {
        return deafened;
    }

    public static boolean isCameraOff() {
        return cameraOff;
    }

    /** Przychodzace polaczenie przy "nie przeszkadzac": bez okienka i dzwieku, widoczne tylko w menu znajomych. */
    public static boolean silent() {
        return silent && state == State.INCOMING;
    }

    public static String peerUuid() {
        return peerUuid;
    }

    public static boolean peerCameraOff() {
        return (peerFlags & 1) != 0;
    }

    public static boolean peerMuted() {
        return (peerFlags & 2) != 0;
    }

    public static boolean peerDeafened() {
        return (peerFlags & 4) != 0;
    }

    public static long seconds() {
        return (System.currentTimeMillis() - stateSince) / 1000;
    }

    /** Czy w ostatniej chwili wysylamy / odbieramy glos (kropki w okienku rozmowy). */
    public static boolean sendingVoice() {
        return System.currentTimeMillis() - audioOutAt < 300;
    }

    public static boolean receivingVoice() {
        return System.currentTimeMillis() - audioInAt < 300;
    }

    public static boolean hasRemoteFrame() {
        return hasRemote;
    }

    public static Identifier remoteId() {
        return REMOTE_ID;
    }

    public static int remoteW() {
        return remoteW;
    }

    public static int remoteH() {
        return remoteH;
    }

    /** Czy rozmowca jest w trybie selfie (jego kamera przed twarza). */
    public static boolean remoteSelfie() {
        return remoteSelfie;
    }

    /** Lokalny render obrazu rozmowcy ma sens tylko w aktywnej rozmowie z wideo. */
    public static boolean localViewWanted() {
        return state == State.ACTIVE && video && !peerCameraOff();
    }

    /** Czy rozmowca jest na tym samym serwerze i jego obraz mozemy narysowac u siebie. */
    private static boolean localPossible(String name) {
        Minecraft mc = Minecraft.getInstance();
        return LocalView.enabled() && name != null && mc.getConnection() != null
                && mc.getConnection().getPlayerInfo(name) != null;
    }

    public static boolean canCall() {
        return ClientSettings.onlineFeatures && socket != null && state == State.IDLE;
    }

    /** Czy aparat ma byc "telefonem w rece" (kamera blisko twarzy, tryb selfie w FaceTime). */
    public static boolean selfie() {
        return state == State.ACTIVE && video && Minecraft.getInstance().options.getCameraType() == CameraType.THIRD_PERSON_FRONT;
    }

    private static void setState(State s) {
        state = s;
        stateSince = System.currentTimeMillis();
    }

    // ---------- polaczenie ----------

    public static void tick(Minecraft mc) {
        long now = System.currentTimeMillis();
        String token = NenkoNet.token();
        if (!ClientSettings.onlineFeatures || token == null) {
            if (socket != null) {
                closeSocket();
            }
            return;
        }
        if (socket == null && !connecting && now - lastConnect > 10_000) {
            lastConnect = now;
            connecting = true;
            HTTP.newWebSocketBuilder().buildAsync(URI.create(WS + token), new Listener()).whenComplete((ws, err) -> {
                connecting = false;
                if (ws != null) {
                    socket = ws;
                }
            });
        }
        if (socket != null && now - lastPing > 30_000) {
            lastPing = now;
            sendText("{\"t\":\"ping\"}");
        }
        if ((state == State.OUTGOING || state == State.INCOMING) && now - stateSince > RING_TIMEOUT_MS) {
            if (state == State.INCOMING) {
                decline();
            } else {
                end();
            }
            Toasts.push(Lang.t("Call timed out"));
        }
        if (state == State.INCOMING && !silent && now - lastRing > 2500) {
            lastRing = now;
            ring();
        }
        if (state == State.ACTIVE) {
            syncSvc();
            syncFlags();
            trackActivity(mc, now);
        }
        if (state == State.ACTIVE && video) {
            syncViewState(now);
            // F5: zwykly cykl kamery (pierwsza osoba -> tyl -> przod) skracamy do przod <-> pierwsza osoba
            if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
                mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            }
        }
    }

    private static long lastRing;

    /** Dwustronna synchronizacja wyciszenia mikrofonu i calej rozmowy z Simple Voice Chat (gdy jest wybrany jako mikrofon). */
    private static void syncSvc() {
        if (!SvcLink.linked()) {
            return;
        }
        boolean sm = SvcLink.muted();
        boolean sd = SvcLink.disabled();
        if (sm != lastSvcMuted) {
            muted = sm;
            if (!sm) {
                deafened = false;
            }
        } else if (muted != lastOurMuted) {
            SvcLink.setMuted(muted);
            sm = muted;
        }
        if (sd != lastSvcDisabled) {
            deafened = sd;
        } else if (deafened != lastOurDeaf) {
            SvcLink.setDisabled(deafened);
            sd = deafened;
        }
        lastSvcMuted = sm;
        lastSvcDisabled = sd;
        lastOurMuted = muted;
        lastOurDeaf = deafened;
    }

    /** Wysyla rozmowcy stan (kamera / mikrofon / wyciszenie) tylko gdy sie zmieni. */
    private static void syncFlags() {
        int flags = (cameraOff ? 1 : 0) | (muted ? 2 : 0) | (deafened ? 4 : 0);
        if (flags != lastFlagsSent) {
            lastFlagsSent = flags;
            sendMedia(5, new byte[] {(byte) flags}, 1);
        }
    }

    /** Gdy gracz nie rusza sie ani nie obraca przez minute, przestajemy wysylac obraz (rozmowca widzi ostatnia klatke). */
    private static void trackActivity(Minecraft mc, long now) {
        if (mc.player == null) {
            return;
        }
        double x = mc.player.getX();
        double y = mc.player.getY();
        double z = mc.player.getZ();
        float yaw = mc.player.getYRot();
        float pitch = mc.player.getXRot();
        if (Math.abs(x - lastX) > 0.02 || Math.abs(y - lastY) > 0.02 || Math.abs(z - lastZ) > 0.02
                || Math.abs(yaw - lastYaw) > 0.5f || Math.abs(pitch - lastPitch) > 0.5f) {
            lastActive = now;
        }
        lastX = x;
        lastY = y;
        lastZ = z;
        lastYaw = yaw;
        lastPitch = pitch;
    }

    /** Mala wiadomosc stanu do rozmowcy: czy jestem w selfie (3) i czy rysuje go lokalnie, wiec wideo niepotrzebne (4). */
    private static void syncViewState(long now) {
        int selfie = selfie() ? 1 : 0;
        int local = LocalView.hasFrame() ? 1 : 0;
        boolean periodic = now - lastSync > (pictureOnly ? 10_000 : 2000);
        if (selfie != lastSelfieSent || periodic) {
            lastSelfieSent = selfie;
            sendMedia(3, new byte[] {(byte) selfie}, 1);
        }
        if (local != lastLocalSent || periodic) {
            lastLocalSent = local;
            sendMedia(4, new byte[] {(byte) local}, 1);
        }
        if (periodic) {
            lastSync = now;
        }
    }

    /** Emotka idzie tym samym polaczeniem co rozmowy. */
    static void sendEmote(JsonObject message) {
        sendText(message.toString());
    }

    private static void closeSocket() {
        WebSocket ws = socket;
        socket = null;
        if (ws != null) {
            try {
                ws.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
            } catch (Exception ignored) {
                // brak
            }
        }
        cleanup();
    }

    private static synchronized void ensureSender() {
        if (senderThread != null && senderThread.isAlive()) {
            return;
        }
        senderThread = new Thread(() -> {
            while (true) {
                try {
                    Object o = OUT.poll(10, TimeUnit.MILLISECONDS);
                    if (o == null) {
                        o = VIDEO_OUT.getAndSet(null);
                    }
                    WebSocket ws = socket;
                    if (o == null || ws == null) {
                        continue;
                    }
                    if (o instanceof String text) {
                        ws.sendText(text, true).get(5, TimeUnit.SECONDS);
                    } else {
                        ws.sendBinary(ByteBuffer.wrap((byte[]) o), true).get(5, TimeUnit.SECONDS);
                    }
                } catch (InterruptedException e) {
                    return;
                } catch (Exception ignored) {
                    // pomijamy te dane
                }
            }
        }, "nenko-call-send");
        senderThread.setDaemon(true);
        senderThread.start();
    }

    private static void sendText(String text) {
        if (socket == null) {
            return;
        }
        ensureSender();
        OUT.offer(text);
    }

    /** Dane medialne: dzwiek idzie kolejka (nie gubimy), z obrazu liczy sie tylko najnowsza klatka. */
    private static void sendMedia(int type, byte[] data, int len) {
        if (socket == null || state != State.ACTIVE) {
            return;
        }
        ensureSender();
        byte[] pkt = new byte[len + 1];
        pkt[0] = (byte) type;
        System.arraycopy(data, 0, pkt, 1, len);
        if (type == 1 || type == 3 || type == 4 || type == 5) {
            if (OUT.size() < 80) {
                OUT.offer(pkt);
            }
        } else {
            VIDEO_OUT.set(pkt);
        }
    }

    private static final class Listener implements WebSocket.Listener {
        @Override
        public void onOpen(WebSocket ws) {
            ws.request(1);
        }

        @Override
        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean lastPart) {
            TEXT.append(data);
            if (lastPart) {
                String text = TEXT.toString();
                TEXT.setLength(0);
                Minecraft.getInstance().execute(() -> handle(text));
            }
            ws.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onBinary(WebSocket ws, ByteBuffer data, boolean lastPart) {
            byte[] chunk = new byte[data.remaining()];
            data.get(chunk);
            binary.write(chunk, 0, chunk.length);
            if (lastPart) {
                byte[] all = binary.toByteArray();
                binary = new ByteArrayOutputStream();
                handleMedia(all);
            }
            ws.request(1);
            return null;
        }

        @Override
        public CompletionStage<?> onClose(WebSocket ws, int code, String reason) {
            Minecraft.getInstance().execute(() -> dropped(ws));
            return null;
        }

        @Override
        public void onError(WebSocket ws, Throwable error) {
            Minecraft.getInstance().execute(() -> dropped(ws));
        }
    }

    private static void dropped(WebSocket ws) {
        if (socket == ws || socket == null) {
            socket = null;
            if (state != State.IDLE) {
                Toasts.push(Lang.t("Call connection lost"));
            }
            cleanup();
        }
    }

    // ---------- sygnalizacja ----------

    private static void handle(String text) {
        JsonObject m;
        try {
            m = JsonParser.parseString(text).getAsJsonObject();
        } catch (Exception e) {
            return;
        }
        String t = m.has("t") ? m.get("t").getAsString() : "";
        switch (t) {
            case "invite" -> {
                if (state != State.IDLE) {
                    return;
                }
                peerUuid = m.get("from").getAsString();
                peerName = m.get("name").getAsString();
                video = m.has("video") && m.get("video").getAsBoolean();
                pictureOnly = m.has("pictureOnly") && m.get("pictureOnly").getAsBoolean();
                silent = ClientSettings.dnd;
                setState(State.INCOMING);
                lastRing = 0;
                if (!silent) {
                    Toasts.push(peerUuid, peerName, video ? Lang.t("is FaceTiming you") : Lang.t("is calling you"));
                }
            }
            case "accepted" -> {
                if (state == State.OUTGOING) {
                    pictureOnly = m.has("pictureOnly") && m.get("pictureOnly").getAsBoolean();
                    startActive();
                }
            }
            case "declined" -> {
                if (state == State.OUTGOING) {
                    Toasts.push(peerUuid, peerName, Lang.t("declined the call"));
                    cleanup();
                }
            }
            case "busy" -> {
                Toasts.push(Lang.t("Busy"));
                cleanup();
            }
            case "unavailable" -> {
                Toasts.push(Lang.t("Friend is offline (needs Nenko Client)"));
                cleanup();
            }
            case "emote" -> Emotes.remote(m.get("from").getAsString(), m.get("e").getAsString());
            case "budget" -> {
                int level = m.has("level") ? m.get("level").getAsInt() : 0;
                // komunikat tylko w trwajacej rozmowie, ktora potrzebuje przesylanego wideo
                if (level >= 1 && budgetLevel < 1 && state == State.ACTIVE && video && !localPossible(peerName)) {
                    Toasts.push(Lang.t("Video is limited right now (server load). Voice still works."));
                }
                budgetLevel = level;
            }
            case "limit" -> {
                Toasts.push(Lang.t("Calls are paused for today (server limit reached). Try again later."));
                cleanup();
            }
            case "cooldown" -> {
                long ms = m.has("wait") ? m.get("wait").getAsLong() : 10_000;
                Toasts.push(Lang.t("Wait a moment before calling again") + " (" + (ms / 1000 + 1) + " s)");
                cleanup();
            }
            case "ended" -> {
                if (state != State.IDLE) {
                    Toasts.push(Lang.t("Call ended"));
                }
                cleanup();
            }
            default -> {
            }
        }
    }

    public static void invite(String uuid, String name, boolean withVideo) {
        if (!canCall()) {
            Toasts.push(Lang.t("Calls unavailable (Online features off or not connected)"));
            return;
        }
        long wait = 10_000 - (System.currentTimeMillis() - lastInviteAt);
        if (wait > 0) {
            Toasts.push(Lang.t("Wait a moment before calling again") + " (" + (wait / 1000 + 1) + " s)");
            return;
        }
        lastInviteAt = System.currentTimeMillis();
        peerUuid = uuid;
        peerName = name;
        video = withVideo;
        setState(State.OUTGOING);
        JsonObject o = new JsonObject();
        o.addProperty("t", "invite");
        o.addProperty("to", uuid);
        o.addProperty("video", withVideo);
        o.addProperty("local", withVideo && localPossible(name));
        sendText(o.toString());
    }

    public static void accept() {
        if (state != State.INCOMING) {
            return;
        }
        sendText("{\"t\":\"accept\"}");
        startActive();
    }

    public static void decline() {
        if (state != State.INCOMING) {
            return;
        }
        sendText("{\"t\":\"decline\"}");
        cleanup();
    }

    public static void end() {
        if (state == State.IDLE) {
            return;
        }
        sendText("{\"t\":\"end\"}");
        cleanup();
    }

    private static void startActive() {
        silent = false;
        ringId++;
        setState(State.ACTIVE);
        minimized = false;
        cameraOff = false;
        deafened = false;
        muted = false;
        peerFlags = 0;
        lastFlagsSent = -1;
        lastActive = System.currentTimeMillis();
        if (SvcLink.linked()) {
            muted = SvcLink.muted();
            deafened = SvcLink.disabled();
            lastSvcMuted = muted;
            lastSvcDisabled = deafened;
            lastOurMuted = muted;
            lastOurDeaf = deafened;
        }
        hasRemote = false;
        remoteSelfie = true;
        peerLocal = false;
        lastSelfieSent = -1;
        lastLocalSent = -1;
        Minecraft mc = Minecraft.getInstance();
        if (video) {
            savedCamera = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        }
        if (pictureOnly) {
            Toasts.push(Lang.t("Daily limit: picture only, without voice."));
        } else if (video && budgetLevel >= 1 && !localPossible(peerName)) {
            Toasts.push(Lang.t("Video is limited right now (server load). Voice still works."));
        }
        startAudio();
    }

    private static void cleanup() {
        stopAudio();
        Minecraft mc = Minecraft.getInstance();
        if (state == State.ACTIVE && video && savedCamera != null) {
            mc.options.setCameraType(savedCamera);
        }
        savedCamera = null;
        hasRemote = false;
        peerLocal = false;
        LocalView.shutdown();
        silent = false;
        pictureOnly = false;
        ringId++;
        if (state == State.ACTIVE || state == State.OUTGOING) {
            hangupSound();
        }
        setState(State.IDLE);
    }

    // ---------- media ----------

    private static void handleMedia(byte[] all) {
        if (all.length < 2 || state != State.ACTIVE) {
            return;
        }
        if (all[0] == 1) {
            audioInAt = System.currentTimeMillis();
            if (!deafened) {
                while (PLAY.size() >= 13) {
                    PLAY.poll();
                }
                byte[] pcm = new byte[(all.length - 1) * 2];
                for (int i = 1; i < all.length; i++) {
                    short s = ulawDecode(all[i]);
                    pcm[(i - 1) * 2] = (byte) s;
                    pcm[(i - 1) * 2 + 1] = (byte) (s >> 8);
                }
                PLAY.offer(pcm);
            }
        } else if (all[0] == 5) {
            peerFlags = all[1];
        } else if (all[0] == 3) {
            remoteSelfie = all[1] != 0;
        } else if (all[0] == 4) {
            peerLocal = all[1] != 0;
        } else if (all[0] == 2 && video) {
            byte[] jpg = java.util.Arrays.copyOfRange(all, 1, all.length);
            WORK.execute(() -> decodeFrame(jpg));
        }
    }

    private static void decodeFrame(byte[] jpg) {
        try {
            java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new ByteArrayInputStream(jpg));
            if (img == null) {
                return;
            }
            int w = img.getWidth();
            int h = img.getHeight();
            int[] px = img.getRGB(0, 0, w, h, null, 0, w);
            // dopasowanie 1:1 do okienka rozmowy (208x117 w pikselach GUI): bez skalowania "najblizszym" na GPU
            int scale = Math.max(1, (int) Math.round(Minecraft.getInstance().getWindow().getGuiScale()));
            int tw = pl.nenko.client.gui.CallUi.videoW() * scale;
            int th = pl.nenko.client.gui.CallUi.videoH() * scale;
            if (w > tw && h > th) {
                px = shrink(px, w, h, tw, th);
                w = tw;
                h = th;
            }
            int[] fpx = px;
            int fw = w;
            int fh = h;
            Minecraft.getInstance().execute(() -> uploadFrame(fpx, fw, fh));
        } catch (Exception ignored) {
            // uszkodzona klatka
        }
    }

    /** Zmniejsza obraz usredniajac pokryte piksele zrodla (ostre i bez poszarpania). */
    private static int[] shrink(int[] src, int sw, int sh, int dw, int dh) {
        int[] out = new int[dw * dh];
        double fx = sw / (double) dw;
        double fy = sh / (double) dh;
        for (int y = 0; y < dh; y++) {
            int y0 = (int) (y * fy);
            int y1 = Math.min(sh, Math.max(y0 + 1, (int) Math.ceil((y + 1) * fy)));
            for (int x = 0; x < dw; x++) {
                int x0 = (int) (x * fx);
                int x1 = Math.min(sw, Math.max(x0 + 1, (int) Math.ceil((x + 1) * fx)));
                int r = 0;
                int g = 0;
                int b = 0;
                for (int j = y0; j < y1; j++) {
                    for (int i = x0; i < x1; i++) {
                        int c = src[j * sw + i];
                        r += (c >> 16) & 0xFF;
                        g += (c >> 8) & 0xFF;
                        b += c & 0xFF;
                    }
                }
                int n = (y1 - y0) * (x1 - x0);
                out[y * dw + x] = ((r / n) << 16) | ((g / n) << 8) | (b / n);
            }
        }
        return out;
    }

    private static void uploadFrame(int[] px, int w, int h) {
        if (state != State.ACTIVE) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (remoteTexture == null || remoteW != w || remoteH != h) {
            NativeImage image = new NativeImage(w, h, false);
            remoteTexture = new DynamicTexture(() -> "nenko_call", image);
            mc.getTextureManager().register(REMOTE_ID, remoteTexture);
            remoteW = w;
            remoteH = h;
        }
        NativeImage image = remoteTexture.getPixels();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                image.setPixel(x, y, 0xFF000000 | px[y * w + x]);
            }
        }
        remoteTexture.upload();
        hasRemote = true;
    }

    /** Wolane zaraz po narysowaniu swiata (przed HUD i ekranami): robi zrzut do wyslania rozmowcy. */
    public static void captureHook() {
        if (state != State.ACTIVE || !video || capturing || peerLocal || pictureOnly || budgetLevel >= 1 || cameraOff
                || System.currentTimeMillis() - lastActive > IDLE_FREEZE_MS) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastVideo < VIDEO_EVERY_MS || VIDEO_OUT.get() != null) {
            return;
        }
        lastVideo = now;
        capturing = true;
        try {
            Compat.capture(img -> WORK.execute(() -> encodeFrame(img)));
        } catch (Exception e) {
            capturing = false;
        }
    }

    /** Zmniejsza zrzut usredniajac piksele (bez poszarpania), koduje do JPEG i wysyla; dziala na watku roboczym. */
    private static void encodeFrame(NativeImage img) {
        try {
            int sw = img.getWidth();
            int sh = img.getHeight();
            int w = VIDEO_W;
            int h = Math.max(1, Math.round(sh * (w / (float) sw)));
            double fx = sw / (double) w;
            double fy = sh / (double) h;
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int r = 0;
                    int g = 0;
                    int b = 0;
                    for (int j = 0; j < 3; j++) {
                        for (int i = 0; i < 3; i++) {
                            int px = Math.min(sw - 1, (int) ((x + (i + 0.5) / 3) * fx));
                            int py = Math.min(sh - 1, (int) ((y + (j + 0.5) / 3) * fy));
                            int c = img.getPixel(px, py);
                            r += (c >> 16) & 0xFF;
                            g += (c >> 8) & 0xFF;
                            b += c & 0xFF;
                        }
                    }
                    out.setRGB(x, y, ((r / 9) << 16) | ((g / 9) << 8) | (b / 9));
                }
            }
            byte[] data = null;
            for (float quality : new float[] {0.8f, 0.65f, 0.5f, 0.38f, 0.28f}) {
                javax.imageio.ImageWriter writer = javax.imageio.ImageIO.getImageWritersByFormatName("jpeg").next();
                javax.imageio.ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(quality);
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                try (javax.imageio.stream.ImageOutputStream ios = javax.imageio.ImageIO.createImageOutputStream(bytes)) {
                    writer.setOutput(ios);
                    writer.write(null, new javax.imageio.IIOImage(out, null, null), param);
                }
                writer.dispose();
                data = bytes.toByteArray();
                if (data.length <= 60_000) {
                    break;
                }
            }
            if (data == null || data.length > 64_000) {
                return; // przekaznik przyjmuje do 64 KB
            }
            sendMedia(2, data, data.length);
        } catch (Exception ignored) {
            // pomijamy klatke
        } finally {
            img.close();
            capturing = false;
        }
    }

    // ---------- dzwiek ----------

    private static void startAudio() {
        if (audioRunning) {
            return;
        }
        audioRunning = true;
        PLAY.clear();
        Thread in = new Thread(CallManager::micLoop, "nenko-call-mic");
        in.setDaemon(true);
        in.start();
        Thread out = new Thread(CallManager::speakerLoop, "nenko-call-speaker");
        out.setDaemon(true);
        out.start();
    }

    private static void stopAudio() {
        audioRunning = false;
        PLAY.clear();
    }

    private static void micLoop() {
        TargetDataLine line = null;
        try {
            line = ClientSettings.openMic();
            line.open(FORMAT, FRAME_BYTES * 4);
            line.start();
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko: brak dostepu do mikrofonu", e);
            Minecraft.getInstance().execute(() -> Toasts.push(Lang.t("Microphone not available")));
            return;
        }
        byte[] pcm = new byte[FRAME_BYTES];
        byte[] enc = new byte[FRAME_BYTES / 2];
        int hang = 0;
        NoiseSuppressor denoiser = NoiseSuppressor.available() ? new NoiseSuppressor() : null;
        while (audioRunning) {
            int read = 0;
            while (read < FRAME_BYTES && audioRunning) {
                int n = line.read(pcm, read, FRAME_BYTES - read);
                if (n <= 0) {
                    break;
                }
                read += n;
            }
            if (read < FRAME_BYTES || muted || pictureOnly || state != State.ACTIVE || SvcLink.micOff()) {
                continue;
            }
            // przed bramka glosu, zeby sam szum jej nie otwieral
            if (ClientSettings.noiseSuppression && denoiser != null) {
                denoiser.process16k(pcm);
            }
            long sum = 0;
            for (int i = 0; i < FRAME_BYTES; i += 2) {
                short s = (short) ((pcm[i] & 0xFF) | (pcm[i + 1] << 8));
                sum += (long) s * s;
                enc[i / 2] = ulawEncode(s);
            }
            double rms = Math.sqrt(sum / (FRAME_BYTES / 2.0));
            if (ClientSettings.pushToTalk) {
                hang = pttHeld ? 6 : 0;
            } else if (rms > 120) {
                hang = 6;
            } else if (hang > 0) {
                hang--;
            }
            if (hang > 0) {
                audioOutAt = System.currentTimeMillis();
                sendMedia(1, enc, enc.length);
            }
        }
        line.stop();
        line.close();
    }

    private static void speakerLoop() {
        SourceDataLine line;
        try {
            line = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, FORMAT));
            line.open(FORMAT, FRAME_BYTES * 3);
            line.start();
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko: brak wyjscia dzwieku", e);
            return;
        }
        boolean playing = false;
        // 20 ms ciszy: bufor nie moze zostac pusty, bo czesc systemow odtwarza wtedy w kolko ostatni fragment
        byte[] quiet = new byte[FRAME_BYTES / 2];
        while (audioRunning) {
            try {
                // krotki bufor (2 ramki = 80 ms), zeby siec nie robila przerw w dzwieku
                if (!playing && PLAY.size() >= 2) {
                    playing = true;
                }
                byte[] pcm = playing ? PLAY.poll() : null;
                if (pcm != null) {
                    line.write(pcm, 0, pcm.length);
                } else if (line.getBufferSize() - line.available() < quiet.length) {
                    // nic nie przyszlo (cisza u rozmowcy): dopelniamy cisza i znow zbieramy bufor
                    playing = false;
                    line.write(quiet, 0, quiet.length);
                } else {
                    Thread.sleep(5);
                }
            } catch (InterruptedException e) {
                break;
            }
        }
        line.stop();
        line.close();
    }

    /** Numer aktualnego dzwonka: zmiana przerywa ten, ktory wlasnie gra. */
    private static volatile int ringId;

    /** Dzwonek przychodzacego polaczenia: krotka melodia w barwie przypominajacej marimbe. */
    private static void ring() {
        double[][] notes = {{659.3, 0.00}, {830.6, 0.11}, {987.8, 0.22}, {1318.5, 0.33}, {987.8, 0.55}, {1318.5, 0.66}};
        play(tune(notes, 1.15, 0.13, 6500), ringId, "nenko-call-ring");
    }

    /** Trzy opadajace tony po rozlaczeniu. */
    private static void hangupSound() {
        double[][] notes = {{659.3, 0.00}, {493.9, 0.13}, {329.6, 0.26}};
        play(tune(notes, 0.60, 0.09, 7500), ringId, "nenko-call-end");
    }

    /** Sklada nuty {czestotliwosc, start w sekundach} w jeden bufor PCM 16 kHz. */
    private static byte[] tune(double[][] notes, double seconds, double decay, int volume) {
        double[] mix = new double[(int) (16000 * seconds)];
        for (double[] note : notes) {
            int from = (int) (note[1] * 16000);
            for (int i = from; i < mix.length; i++) {
                double t = (i - from) / 16000.0;
                double env = Math.min(1, t / 0.004) * Math.exp(-t / decay);
                mix[i] += env * (Math.sin(2 * Math.PI * note[0] * t) + 0.3 * Math.exp(-t / 0.04) * Math.sin(2 * Math.PI * note[0] * 3 * t));
            }
        }
        byte[] buf = new byte[mix.length * 2];
        for (int i = 0; i < mix.length; i++) {
            short v = (short) Math.max(-32767, Math.min(32767, mix[i] * volume));
            buf[i * 2] = (byte) v;
            buf[i * 2 + 1] = (byte) (v >> 8);
        }
        return buf;
    }

    private static void play(byte[] buf, int id, String name) {
        Thread t = new Thread(() -> {
            try {
                SourceDataLine line = (SourceDataLine) AudioSystem.getLine(new DataLine.Info(SourceDataLine.class, FORMAT));
                line.open(FORMAT);
                line.start();
                // kawalkami po 20 ms, zeby odebranie od razu uciszylo dzwonek
                for (int off = 0; off < buf.length && id == ringId; off += 640) {
                    line.write(buf, off, Math.min(640, buf.length - off));
                }
                if (id == ringId) {
                    line.drain();
                } else {
                    line.flush();
                }
                line.close();
            } catch (Exception ignored) {
                // brak dzwieku
            }
        }, name);
        t.setDaemon(true);
        t.start();
    }

    // ---------- mu-law ----------

    private static byte ulawEncode(short sample) {
        int s = sample;
        int sign = (s >> 8) & 0x80;
        if (sign != 0) {
            s = -s;
        }
        if (s > 32635) {
            s = 32635;
        }
        s += 0x84;
        int exp = 7;
        for (int mask = 0x4000; (s & mask) == 0 && exp > 0; mask >>= 1) {
            exp--;
        }
        int mant = (s >> (exp + 3)) & 0x0F;
        return (byte) ~(sign | (exp << 4) | mant);
    }

    private static short ulawDecode(byte b) {
        int u = ~b & 0xFF;
        int sign = u & 0x80;
        int exp = (u >> 4) & 7;
        int mant = u & 0x0F;
        int s = ((mant << 3) + 0x84) << exp;
        s -= 0x84;
        return (short) (sign != 0 ? -s : s);
    }
}
