package pl.nenko.client;

/** 26.3+ ma wbudowany Borderless Fullscreen (SDL3), wiec ustawienie sie tu nie pojawia (zastepnik tylko dla kompilacji). */
public final class Borderless {
    private Borderless() {
    }

    public static void settingChanged() {
    }

    public static boolean nativeSupport() {
        return true;
    }

    public static boolean active() {
        return false;
    }

    public static boolean applied() {
        return false;
    }

    public static boolean toggleFullscreen() {
        return false;
    }
}
