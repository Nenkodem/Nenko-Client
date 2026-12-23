package pl.nenko.client.module.impl;

import pl.nenko.client.module.Module;

/** 26.3+ ma wbudowany Borderless Fullscreen (SDL3), wiec modul sie tu nie pojawia (zastepnik tylko dla kompilacji). */
public class BorderlessModule extends Module {
    public BorderlessModule() {
        super("borderless", "Borderless Fullscreen", false);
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
