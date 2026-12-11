package pl.nenko.client;

import net.minecraft.client.gui.GuiGraphics;

/** Tryb "ten sam serwer" jest tylko w 1.21.11; tu puste metody. */
public final class LocalView {
    private LocalView() {
    }

    public static boolean supported() {
        return false;
    }

    public static boolean enabled() {
        return false;
    }

    public static void toggle() {
    }

    public static boolean rendering() {
        return false;
    }

    public static boolean hasFrame() {
        return false;
    }

    public static boolean cameraSelfie() {
        return CallManager.selfie();
    }

    public static void draw(GuiGraphics g, int x, int y, int w, int h) {
    }

    public static void shutdown() {
    }

    public static void afterFrame() {
    }
}
