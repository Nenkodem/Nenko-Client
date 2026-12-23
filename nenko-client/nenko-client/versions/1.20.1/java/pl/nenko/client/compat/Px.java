package pl.nenko.client.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.ByteArrayInputStream;
import java.util.Optional;

/**
 * 1.20.1: NativeImage w ABGR i brak sprite'ow GUI - elementy HUD wycinamy ze starych arkuszy
 * icons.png / widgets.png / inventory.png.
 */
public final class Px {
    private Px() {
    }

    private record Region(ResourceLocation sheet, int u, int v, int w, int h, int tw, int th) {
    }

    private static final ResourceLocation ICONS = new ResourceLocation("textures/gui/icons.png");
    private static final ResourceLocation WIDGETS = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation INVENTORY = new ResourceLocation("textures/gui/container/inventory.png");

    private static Region sheet(ResourceLocation sheet, int u, int v, int w, int h) {
        return new Region(sheet, u, v, w, h, 256, 256);
    }

    /** Region dla nazwy sprite'a z nowszych wersji (np. "hud/hotbar"); null, gdy to zwykla tekstura. */
    private static Region region(ResourceLocation id) {
        String p = id.getPath();
        if (p.startsWith("textures/gui/sprites/")) {
            p = p.substring("textures/gui/sprites/".length(), p.length() - ".png".length());
        }
        if (p.startsWith("mob_effect/")) {
            return new Region(new ResourceLocation(id.getNamespace(), "textures/" + p + ".png"), 0, 0, 18, 18, 18, 18);
        }
        if (p.startsWith("server_list/ping")) {
            char n = p.charAt(p.length() - 1);
            int row = n >= '1' && n <= '5' ? '5' - n : 5;
            return sheet(ICONS, p.startsWith("server_list/pinging") ? 10 : 0, 176 + row * 8, 10, 8);
        }
        return switch (p) {
            case "hud/hotbar" -> sheet(WIDGETS, 0, 0, 182, 22);
            case "hud/hotbar_selection" -> sheet(WIDGETS, 0, 22, 24, 23);
            case "hud/hotbar_offhand_left" -> sheet(WIDGETS, 24, 22, 29, 24);
            case "hud/experience_bar_background" -> sheet(ICONS, 0, 64, 182, 5);
            case "hud/heart/container" -> sheet(ICONS, 16, 0, 9, 9);
            case "hud/heart/full" -> sheet(ICONS, 52, 0, 9, 9);
            case "hud/heart/half" -> sheet(ICONS, 61, 0, 9, 9);
            case "hud/food_empty" -> sheet(ICONS, 16, 27, 9, 9);
            case "hud/food_full" -> sheet(ICONS, 52, 27, 9, 9);
            case "hud/food_half" -> sheet(ICONS, 61, 27, 9, 9);
            case "hud/crosshair" -> sheet(ICONS, 0, 0, 15, 15);
            case "hud/effect_background" -> sheet(INVENTORY, 141, 166, 24, 24);
            case "hud/effect_background_ambient" -> sheet(INVENTORY, 165, 166, 24, 24);
            default -> null;
        };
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

    /** Zasob jak w nowszych wersjach; dla sprite'ow zwraca obrazek wyciety z arkusza. */
    public static Optional<Resource> resource(ResourceLocation id) {
        Region r = id.getPath().startsWith("textures/gui/sprites/") ? region(id) : null;
        var manager = Minecraft.getInstance().getResourceManager();
        if (r == null) {
            return manager.getResource(id);
        }
        Optional<Resource> sheet = manager.getResource(r.sheet());
        if (sheet.isEmpty()) {
            return Optional.empty();
        }
        try (var in = sheet.get().open(); NativeImage src = NativeImage.read(in);
             NativeImage out = new NativeImage(r.w(), r.h(), true)) {
            int scale = Math.max(1, src.getWidth() / r.tw());
            for (int y = 0; y < r.h(); y++) {
                for (int x = 0; x < r.w(); x++) {
                    out.setPixelRGBA(x, y, src.getPixelRGBA((r.u() + x) * scale, (r.v() + y) * scale));
                }
            }
            byte[] png = out.asByteArray();
            return Optional.of(new Resource(sheet.get().source(), () -> new ByteArrayInputStream(png)));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static void draw(GuiGraphics g, ResourceLocation tex, int x, int y, float u, float v,
                             int w, int h, int uw, int vh, int tw, int th) {
        Region r = region(tex);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (r == null) {
            g.blit(tex, x, y, w, h, u, v, uw, vh, tw, th);
        } else {
            g.blit(r.sheet(), x, y, w, h, r.u() + u, r.v() + v, uw, vh, r.tw(), r.th());
        }
    }

    private static void tint(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        RenderSystem.setShaderColor(((argb >> 16) & 0xFF) / 255f, ((argb >> 8) & 0xFF) / 255f, (argb & 0xFF) / 255f,
                a == 0f ? 1f : a);
    }

    /** (tekstura, x, y, u, v, w, h, tw, th). */
    public static void blit(GuiGraphics g, ResourceLocation tex, int x, int y, float u, float v,
                            int w, int h, int tw, int th) {
        draw(g, tex, x, y, u, v, w, h, w, h, tw, th);
    }

    /** (tekstura, x, y, u, v, w, h, uw, vh, tw, th). */
    public static void blit(GuiGraphics g, ResourceLocation tex, int x, int y, float u, float v,
                            int w, int h, int uw, int vh, int tw, int th) {
        draw(g, tex, x, y, u, v, w, h, uw, vh, tw, th);
    }

    /** Z tintem ARGB: (tekstura, x, y, u, v, w, h, tw, th, tint). */
    public static void blit(GuiGraphics g, ResourceLocation tex, int x, int y, float u, float v,
                            int w, int h, int tw, int th, int color) {
        tint(color);
        draw(g, tex, x, y, u, v, w, h, w, h, tw, th);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** Z tintem ARGB: (tekstura, x, y, u, v, w, h, uw, vh, tw, th, tint). */
    public static void blit(GuiGraphics g, ResourceLocation tex, int x, int y, float u, float v,
                            int w, int h, int uw, int vh, int tw, int th, int color) {
        tint(color);
        draw(g, tex, x, y, u, v, w, h, uw, vh, tw, th);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }

    public static void sprite(GuiGraphics g, ResourceLocation id, int x, int y, int w, int h) {
        Region r = region(id);
        if (r != null) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            g.blit(r.sheet(), x, y, w, h, r.u(), r.v(), r.w(), r.h(), r.tw(), r.th());
        }
    }

    public static void sprite(GuiGraphics g, ResourceLocation id, int x, int y, int w, int h, int color) {
        tint(color);
        sprite(g, id, x, y, w, h);
        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
    }
}
