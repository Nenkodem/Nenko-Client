package pl.nenko.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * FaceTime w trybie "ten sam serwer" (eksperyment): zamiast wysylac obraz przez internet, rysujemy swiat
 * drugi raz z kamery rozmowcy (jego gracz jest u nas zaladowany) do osobnej tekstury.
 * Czesc zalezna od wersji gry jest w LocalViewBackend (nakladki versions/). Gdy cos pojdzie nie tak, tryb sam sie wylacza i wraca zwykle wideo.
 */
public final class LocalView {
    private static final Logger LOG = LoggerFactory.getLogger("NenkoLocalView");
    private static final long MIN_EVERY_MS = 8;
    private static final long MAX_EVERY_MS = 50;
    private static long everyMs = 16;
    private static final double MAX_DIST = 48.0;

    private static volatile boolean enabled = true;
    private static volatile boolean failed;
    private static boolean rendering;
    private static long lastRender;
    private static volatile long lastFrame;

    private LocalView() {
    }

    public static boolean supported() {
        return true;
    }

    public static boolean enabled() {
        return enabled && !failed;
    }

    public static void toggle() {
        failed = false;
        enabled = !enabled;
        if (!enabled) {
            shutdown();
        }
    }

    public static boolean rendering() {
        return rendering;
    }

    /** Czy mamy swiezy obraz z lokalnego renderu (wtedy nie potrzebujemy wideo od rozmowcy). */
    public static boolean hasFrame() {
        return enabled && !failed && System.currentTimeMillis() - lastFrame < 700;
    }

    /** Kamera "selfie" w ramach naszego renderu to selfie rozmowcy, poza nim - nasze. */
    public static boolean cameraSelfie() {
        return rendering ? CallManager.remoteSelfie() : CallManager.selfie();
    }

    public static void draw(GuiGraphics g, int x, int y, int w, int h) {
        LocalViewBackend.draw(g, x, y, w, h);
    }

    public static void shutdown() {
        lastFrame = 0;
        failed = false;
        LocalViewBackend.release(Minecraft.getInstance());
    }

    private static AbstractClientPlayer find(Minecraft mc, String name) {
        if (mc.level == null || name == null || name.isEmpty()) {
            return null;
        }
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p != mc.player && name.equalsIgnoreCase(p.getName().getString())) {
                return p;
            }
        }
        return null;
    }

    /** Wolane na koncu klatki (po narysowaniu naszego widoku i GUI). */
    public static void afterFrame() {
        if (!enabled || failed || rendering || !CallManager.localViewWanted()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        if (now - lastRender < everyMs || mc.level == null || mc.player == null) {
            return;
        }
        AbstractClientPlayer p = find(mc, CallManager.peerName());
        if (p == null || p.distanceToSqr(mc.player) > MAX_DIST * MAX_DIST) {
            lastFrame = 0;
            return;
        }
        lastRender = now;
        int w = Math.max(64, mc.getWindow().getWidth() / 2);
        int h = Math.max(64, mc.getWindow().getHeight() / 2);

        Entity prevCam = mc.getCameraEntity();
        CameraType prevType = mc.options.getCameraType();
        long t0 = System.nanoTime();
        rendering = true;
        try {
            LocalViewBackend.ensure(mc, w, h);
            mc.options.setCameraType(CallManager.remoteSelfie() ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON);
            mc.setCameraEntity(p);
            LocalViewBackend.render(mc);
            lastFrame = System.currentTimeMillis();
        } catch (Throwable t) {
            failed = true;
            LOG.error("Local FaceTime view failed, falling back to normal video", t);
        } finally {
            try {
                mc.options.setCameraType(prevType);
                mc.setCameraEntity(prevCam);
                LocalViewBackend.restore(mc);
            } catch (Throwable t) {
                LOG.error("Could not restore camera after local view", t);
            }
            rendering = false;
            // im drozszy drugi render, tym rzadziej go robimy (celujemy w ~60 klatek, ale oszczedzamy FPS)
            long costMs = (System.nanoTime() - t0) / 1_000_000L;
            everyMs = Math.max(MIN_EVERY_MS, Math.min(MAX_EVERY_MS, costMs * 3));
        }
    }
}
