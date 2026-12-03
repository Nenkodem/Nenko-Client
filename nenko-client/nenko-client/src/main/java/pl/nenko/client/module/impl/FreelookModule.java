package pl.nenko.client.module.impl;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.util.Mth;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;

/**
 * Freelook: domyslnie przytrzymaj klawisz (Left Alt) i rozgladaj sie kamera,
 * a gracz dalej patrzy w swoja strone. W ustawieniach mozna wlaczyc tryb "toggle":
 * klikniecie wlacza freelook, kolejne wylacza.
 */
public class FreelookModule extends Module {
    private static boolean active;
    private static float yaw;
    private static float pitch;

    private static boolean invertY;

    private final BoolSetting toggleMode;
    private final BoolSetting invertPitch;

    private boolean toggled;
    private CameraType previous = CameraType.FIRST_PERSON;

    public FreelookModule() {
        super("freelook", "Freelook", false);
        addSetting(new KeySetting("key", "Key", () -> NenkoClient.FREELOOK_KEY));
        toggleMode = addSetting(new BoolSetting("toggle", "Toggle mode", false));
        invertPitch = addSetting(new BoolSetting("invert", "Invert Y", false));
    }

    public static boolean isActive() {
        return active;
    }

    public static float getYaw() {
        return yaw;
    }

    public static float getPitch() {
        return pitch;
    }

    /** Ruch myszka; zwraca true, jesli freelook go przejal (gracz sie wtedy nie obraca). */
    public static boolean onTurn(double yawDelta, double pitchDelta) {
    if (!active) {
        return false;
    }

    yaw += (float) yawDelta * 0.15f;
    pitch = Mth.clamp(
        pitch + (float) pitchDelta * 0.15f * (invertY ? 1.0f : -1.0f),
        -90.0f,
        90.0f
    );

    return true;
}

    @Override
    public void onTick() {
        invertY = invertPitch.get();
        KeyMapping key = NenkoClient.FREELOOK_KEY;
        boolean want;
        if (toggleMode.get()) {
            while (key.consumeClick()) {
                toggled = !toggled;
            }
            if (mc.screen != null) {
                toggled = false;
            }
            want = toggled && mc.player != null;
        } else {
            while (key.consumeClick()) {
                // oproznia zalegle klikniecia
            }
            toggled = false;
            want = key.isDown() && mc.screen == null && mc.player != null;
        }

        if (want && !active) {
            start();
        } else if (!want && active) {
            stop();
        }
    }

    @Override
    public void onDisable() {
        toggled = false;
        if (active) {
            stop();
        }
    }

    private void start() {
        yaw = mc.player.getYRot();
        pitch = mc.player.getXRot();
        previous = mc.options.getCameraType();
        if (previous == CameraType.FIRST_PERSON) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        active = true;
    }

    private void stop() {
        active = false;
        mc.options.setCameraType(previous);
    }
}
