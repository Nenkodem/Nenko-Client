package pl.nenko.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** 26.x: widok lokalny FaceTime (render swiata do wlasnego celu) jeszcze niedostepny, rozmowa uzywa zwyklego obrazu. */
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
        return false;
    }

    public static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h) {
    }

    public static void shutdown() {
    }

    public static void afterFrame() {
    }
}
