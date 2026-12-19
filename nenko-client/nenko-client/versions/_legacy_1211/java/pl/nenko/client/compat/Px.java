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

    /** blit jak w nowszych wersjach: (tekstura, x, y, u, v, w, h, tw, th). */
    public static void blit(net.minecraft.client.gui.GuiGraphics g, net.minecraft.resources.ResourceLocation tex,
                            int x, int y, float u, float v, int w, int h, int tw, int th) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(tex, x, y, w, h, u, v, w, h, tw, th);
    }

    /** (tekstura, x, y, u, v, w, h, uw, vh, tw, th). */
    public static void blit(net.minecraft.client.gui.GuiGraphics g, net.minecraft.resources.ResourceLocation tex,
                            int x, int y, float u, float v, int w, int h, int uw, int vh, int tw, int th) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(tex, x, y, w, h, u, v, uw, vh, tw, th);
    }

    /** Z tintem ARGB: (tekstura, x, y, u, v, w, h, tw, th, tint). */
    public static void blit(net.minecraft.client.gui.GuiGraphics g, net.minecraft.resources.ResourceLocation tex,
                            int x, int y, float u, float v, int w, int h, int tw, int th, int tint) {
        float a = ((tint >>> 24) & 0xFF) / 255f;
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((tint >> 16) & 0xFF) / 255f,
                ((tint >> 8) & 0xFF) / 255f, (tint & 0xFF) / 255f, a == 0f ? 1f : a);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(tex, x, y, w, h, u, v, w, h, tw, th);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** Z tintem ARGB: (tekstura, x, y, u, v, w, h, uw, vh, tw, th, tint). */
    public static void blit(net.minecraft.client.gui.GuiGraphics g, net.minecraft.resources.ResourceLocation tex,
                            int x, int y, float u, float v, int w, int h, int uw, int vh, int tw, int th, int tint) {
        float a = ((tint >>> 24) & 0xFF) / 255f;
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((tint >> 16) & 0xFF) / 255f,
                ((tint >> 8) & 0xFF) / 255f, (tint & 0xFF) / 255f, a == 0f ? 1f : a);
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        g.blit(tex, x, y, w, h, u, v, uw, vh, tw, th);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void sprite(net.minecraft.client.gui.GuiGraphics g, net.minecraft.resources.ResourceLocation id,
                              int x, int y, int w, int h) {
        g.blitSprite(id, x, y, w, h);
    }

    public static void sprite(net.minecraft.client.gui.GuiGraphics g, net.minecraft.resources.ResourceLocation id,
                              int x, int y, int w, int h, int tint) {
        float a = ((tint >>> 24) & 0xFF) / 255f;
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(((tint >> 16) & 0xFF) / 255f,
                ((tint >> 8) & 0xFF) / 255f, (tint & 0xFF) / 255f, a == 0f ? 1f : a);
        g.blitSprite(id, x, y, w, h);
        com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
}
