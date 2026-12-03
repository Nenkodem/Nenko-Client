package pl.nenko.client.module.impl;

import net.minecraft.client.KeyMapping;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;

/**
 * Zoom: domyslnie przytrzymaj klawisz (C). W ustawieniach mozna wlaczyc tryb "toggle":
 * jedno klikniecie wlacza zoom, a drugie wylacza. Przyblizenie wchodzi plynnie (animacja),
 * a kolkiem myszy mozna przyblizac mocniej albo mniej.
 */
public class ZoomModule extends Module {
    private static final float DEFAULT_ZOOM = 4.0f;
    private static final float MIN_ZOOM = 1.2f;
    private static final float MAX_ZOOM = 40.0f;
    private static final float SCROLL_STEP = 1.15f;
    /** Im wieksze, tym szybsza animacja. */
    private static final float SPEED = 14.0f;

    private static ZoomModule instance;

    private final BoolSetting toggleMode;

    private boolean toggled;
    private float factor = 1.0f;
    private float target = 1.0f;
    private float userZoom = DEFAULT_ZOOM;
    private long lastNanos = System.nanoTime();

    public ZoomModule() {
        super("zoom", "Zoom", false);
        addSetting(new KeySetting("key", "Key", () -> NenkoClient.ZOOM_KEY));
        toggleMode = addSetting(new BoolSetting("toggle", "Toggle mode", false));
        instance = this;
    }

    private boolean holding() {
        if (!isEnabled() || mc.screen != null) {
            return false;
        }
        return toggleMode.get() ? toggled : NenkoClient.ZOOM_KEY.isDown();
    }

    @Override
    public void onTick() {
        KeyMapping key = NenkoClient.ZOOM_KEY;
        if (toggleMode.get()) {
            while (key.consumeClick()) {
                toggled = !toggled;
            }
        } else {
            while (key.consumeClick()) {
                // oproznia zalegle klikniecia
            }
            toggled = false;
        }
        target = holding() ? userZoom : 1.0f;
    }

    @Override
    public void onDisable() {
        toggled = false;
        target = 1.0f;
        factor = 1.0f;
    }

    /** Wywolywane przy liczeniu FOV (co klatke): zwraca FOV po zoomie. */
    public static float modifyFov(float fov) {
        return instance == null ? fov : instance.apply(fov);
    }

    private float apply(float fov) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - lastNanos) / 1.0e9f);
        lastNanos = now;

        // plynne dochodzenie do celu (wygladzanie wykladnicze)
        factor += (target - factor) * (1.0f - (float) Math.exp(-dt * SPEED));
        if (Math.abs(factor - target) < 0.001f) {
            factor = target;
        }
        if (factor <= 1.001f) {
            return fov;
        }
        double half = Math.toRadians(fov) / 2.0;
        return (float) Math.toDegrees(2.0 * Math.atan(Math.tan(half) / factor));
    }

    /** Kolko myszy: zwraca true, jesli zuzylo przewijanie (wtedy nie zmienia sie slot w pasku). */
    public static boolean onScroll(double yOffset) {
        if (instance == null || !instance.holding()) {
            return false;
        }
        float next = (float) (instance.userZoom * Math.pow(SCROLL_STEP, yOffset));
        instance.userZoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, next));
        instance.target = instance.userZoom;
        return true;
    }
}
