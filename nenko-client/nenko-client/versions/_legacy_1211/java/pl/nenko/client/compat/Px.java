package pl.nenko.client.compat;

import com.mojang.blaze3d.platform.NativeImage;

/** 1.21.1: NativeImage trzyma piksele w ABGR; reszta kodu uzywa ARGB (jak nowsze wersje). */
public final class Px {
    private Px() {
    }

    private static int swap(int c) {
        return (c & 0xFF00FF00) | ((c & 0xFF) << 16) | ((c >> 16) & 0xFF);
    }

    public static int get(NativeImage img, int x, int y) {
        return swap(img.getPixelRGBA(x, y));
    }

    public static void set(NativeImage img, int x, int y, int argb) {
        img.setPixelRGBA(x, y, swap(argb));
    }
}
