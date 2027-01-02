package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Theme;

/**
 * Pomocnicze funkcje do rysowania menu. Zaokraglone ksztalty to gotowe, wygladzone obrazki
 * (assets/nenkoclient/textures/gui) skladane z 9 czesci, wiec wygladaja gladko i nie obciazaja gry.
 * Czcionka zostaje ta z Minecrafta.
 */
public final class Ui {
    /**
     * Obrazek zaokraglonego ksztaltu: size = bok obrazka w pikselach, corner = promien rogu w pikselach,
     * units = promien rogu w jednostkach GUI, hollow = sama ramka (srodek przezroczysty).
     */
    public record Skin(Identifier id, int size, int corner, int units, boolean hollow) {
    }

    private static Skin skin(String name, int size, int corner, int units, boolean hollow) {
        return new Skin(Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID, "textures/gui/" + name + ".png"),
                size, corner, units, hollow);
    }

    public static final Skin PANEL = skin("panel", 100, 48, 12, false);
    /** Przycisk Nenko: prostokat z zaokraglonymi rogami: wypelnienie i sama ramka. */
    public static final Skin PILL = skin("nbtn", 96, 28, 9, false);
    /** Cienka ramka elementow HUD (te same rogi co HUD_TINT). */
    public static final Skin HUD_BORDER = skin("nbtn_o", 96, 28, 6, true);
    public static final Skin PILL_O = skin("nbtn_o", 96, 28, 9, true);
    public static final Skin PANEL_O = skin("panel_o", 100, 48, 12, true);
    public static final Skin SIDEBAR = skin("sidebar", 76, 36, 9, false);
    public static final Skin TAB = skin("tab", 52, 24, 6, false);
    public static final Skin TILE = skin("tile", 76, 36, 9, false);
    public static final Skin TILE_HOVER = skin("tile_hover", 76, 36, 9, false);
    public static final Skin TILE_O_ON = skin("tile_o_on", 76, 36, 9, true);
    public static final Skin TILE_O_HOVER = skin("tile_o_hover", 76, 36, 9, true);
    public static final Skin BTN = skin("btn", 44, 20, 5, false);
    public static final Skin BTN_HOVER = skin("btn_hover", 44, 20, 5, false);
    public static final Skin BTN_O = skin("btn_o", 44, 20, 5, true);
    public static final Skin BTN_O_HOVER = skin("btn_o_hover", 44, 20, 5, true);
    public static final Skin TRACK_ON = skin("track_on", 60, 28, 7, false);
    public static final Skin TRACK_OFF = skin("track_off", 60, 28, 7, false);
    public static final Skin KNOB = skin("knob", 44, 20, 5, false);
    public static final Skin HUD = skin("hud", 100, 48, 6, false);
    public static final Skin HUD_TINT = skin("hud_w", 100, 48, 6, false);
    public static final Skin HUD_DOWN = skin("hud_down", 100, 48, 6, false);
    public static final Skin FRAME_ACCENT = skin("frame_accent", 68, 32, 4, true);
    public static final Skin FRAME_SOFT = skin("frame_soft", 68, 32, 4, true);
    public static final Skin FRAME_WHITE = skin("frame_white", 68, 32, 4, true);

    private Ui() {
    }

    /** W czarnym motywie nie ma obramowek (ramka elementow HUD zostaje); zaznaczenie to jasniejsze tlo. */
    private static boolean hidden(Skin s) {
        return Theme.black && (s == PILL_O || s == PANEL_O || s == TILE_O_ON || s == TILE_O_HOVER || s == BTN_O
                || s == BTN_O_HOVER || s == FRAME_ACCENT || s == FRAME_SOFT);
    }

    private static void blit(GuiGraphics g, Skin s, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w <= 0 || h <= 0) {
            return;
        }
        g.blit(RenderPipelines.GUI_TEXTURED, Theme.tex(s.id()), x, y, (float) u, (float) v, w, h, uw, vh, s.size(), s.size());
    }

    private static void blit(GuiGraphics g, Skin s, int x, int y, int w, int h, int u, int v, int uw, int vh, int tint) {
        if (w <= 0 || h <= 0) {
            return;
        }
        g.blit(RenderPipelines.GUI_TEXTURED, Theme.tex(s.id()), x, y, (float) u, (float) v, w, h, uw, vh, s.size(), s.size(),
                tint);
    }

    private static final Identifier SYNC_ICON = Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID, "textures/font/sync.png");
    /** Liczba klatek obrotu ikony synchronizacji (pasek klatek 48x48). */
    public static final int SYNC_FRAMES = 16;

    public static void syncIcon(GuiGraphics g, int x, int y, int size, int frame, int tint) {
        g.blit(RenderPipelines.GUI_TEXTURED, SYNC_ICON, x, y, frame * 48f, 0f, size, size, 48, 48, 48 * SYNC_FRAMES, 48, tint);
    }

    /** Rysuje caly kwadratowy obrazek (bok texSize px) w prostokacie x, y, w, h, z barwa ARGB. */
    public static void blitTinted(GuiGraphics g, Identifier id, int x, int y, int w, int h, int texSize, int tint) {
        g.blit(RenderPipelines.GUI_TEXTURED, Theme.tex(id), x, y, 0f, 0f, w, h, texSize, texSize, texSize, texSize, tint);
    }

    /** Jak draw9, ale z barwa i przezroczystoscia (ARGB) - do bialych obrazkow, np. HUD_TINT. */
    public static void draw9Tinted(GuiGraphics g, Skin s, int x, int y, int w, int h, int tint) {
        if (hidden(s)) {
            return;
        }
        int c = Math.min(s.units(), Math.min(w, h) / 2);
        int k = s.corner();
        int size = s.size();
        int mid = size - 2 * k;
        int far = size - k;
        blit(g, s, x, y, c, c, 0, 0, k, k, tint);
        blit(g, s, x + w - c, y, c, c, far, 0, k, k, tint);
        blit(g, s, x, y + h - c, c, c, 0, far, k, k, tint);
        blit(g, s, x + w - c, y + h - c, c, c, far, far, k, k, tint);
        blit(g, s, x + c, y, w - 2 * c, c, k, 0, mid, k, tint);
        blit(g, s, x + c, y + h - c, w - 2 * c, c, k, far, mid, k, tint);
        blit(g, s, x, y + c, c, h - 2 * c, 0, k, k, mid, tint);
        blit(g, s, x + w - c, y + c, c, h - 2 * c, far, k, k, mid, tint);
        blit(g, s, x + c, y + c, w - 2 * c, h - 2 * c, k, k, mid, mid, tint);
    }

    /** Rysuje zaokraglony ksztalt (obrazek skladany z 9 czesci) w prostokacie x, y, w, h. */
    public static void draw9(GuiGraphics g, Skin s, int x, int y, int w, int h) {
        if (hidden(s)) {
            int light = s == TILE_O_ON || s == FRAME_ACCENT ? 0x1EFFFFFF
                    : s == FRAME_SOFT || s == BTN_O ? 0x12FFFFFF : 0;
            if (light != 0) {
                draw9Tinted(g, PILL, x, y, w, h, light);
            }
            return;
        }
        int c = Math.min(s.units(), Math.min(w, h) / 2);
        int k = s.corner();
        int size = s.size();
        int mid = size - 2 * k;
        int far = size - k;
        // rogi
        blit(g, s, x, y, c, c, 0, 0, k, k);
        blit(g, s, x + w - c, y, c, c, far, 0, k, k);
        blit(g, s, x, y + h - c, c, c, 0, far, k, k);
        blit(g, s, x + w - c, y + h - c, c, c, far, far, k, k);
        // krawedzie
        blit(g, s, x + c, y, w - 2 * c, c, k, 0, mid, k);
        blit(g, s, x + c, y + h - c, w - 2 * c, c, k, far, mid, k);
        blit(g, s, x, y + c, c, h - 2 * c, 0, k, k, mid);
        blit(g, s, x + w - c, y + c, c, h - 2 * c, far, k, k, mid);
        // srodek
        if (!s.hollow()) {
            blit(g, s, x + c, y + c, w - 2 * c, h - 2 * c, k, k, mid, mid);
        }
    }

    public static boolean inRect(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Przycisk w stylu Nenko: ciemne wypelnienie, zielona ramka, zaokraglone rogi. */
    public static void nenkoButton(GuiGraphics g, int x, int y, int w, int h, String label, boolean hover, boolean selected) {
        float t = hover || selected ? 1f : 0f;
        draw9Tinted(g, PILL, x, y, w, h, lerpColor(Theme.black ? 0xF01E1E22 : 0xE0101418, Theme.black ? 0xF0323238 : 0xF01B3326, t));
        draw9Tinted(g, PILL_O, x, y, w, h, lerpColor(Theme.c(0xFF1F8F52), Theme.c(0xFF39E58A), t));
        Minecraft mc = Minecraft.getInstance();
        float scale = Math.min(1.1f, (w - 16f) / Math.max(1, NenkoFont.width(mc.font, label)));
        if (!iconText(g, label, x, y, w, h, scale, 0xFFFFFFFF)) {
            centeredText(g, label, x + w / 2, y + Math.round((h - 9 * scale) / 2f) + 1, scale, 0xFFFFFFFF);
        }
    }

    /**
     * Ikonka i napis razem wysrodkowane w przycisku. Zwraca false, gdy napis nie ma ikonki albo przycisk jest
     * na nia za waski - wtedy trzeba narysowac sam napis.
     */
    static boolean iconText(GuiGraphics g, String label, int x, int y, int w, int h, float scale, int color) {
        String icon = ButtonIcons.of(label);
        if (icon == null) {
            return false;
        }
        String text = ButtonIcons.strip(label);
        Minecraft mc = Minecraft.getInstance();
        float total = (NenkoFont.width(mc.font, text) + 9 + 4) * scale;
        if (total > w - 8) {
            scale *= (w - 8) / total;
            total = w - 8;
            if (scale < 0.65f) {
                return false;
            }
        }
        int size = Math.max(7, Math.round(10 * scale));
        int left = Math.round(x + (w - total) / 2f);
        pl.nenko.client.Icons.drawUi(g, icon, left, y + Math.round((h - size) / 2f), size, color);
        text(g, text, left + Math.round(13 * scale), y + Math.round((h - 9 * scale) / 2f) + 1, scale, color);
        return true;
    }

    /** Przycisk z wartoscia ustawienia (klawisz, wybor z listy): sam napis, bez ikonki. */
    public static void valueButton(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean hovered) {
        draw9(graphics, hovered ? BTN_HOVER : BTN, x, y, w, h);
        draw9(graphics, hovered ? BTN_O_HOVER : BTN_O, x, y, w, h);
        Minecraft mc = Minecraft.getInstance();
        NenkoFont.draw(graphics, mc.font, label, x + (w - NenkoFont.width(mc.font, label)) / 2, y + (h - 8) / 2, Theme.TEXT);
    }

    /** Rysuje tekst od lewej strony x, w podanej skali. */
    public static void text(GuiGraphics graphics, String text, int x, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        NenkoFont.draw(graphics, mc.font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    /** Rysuje tekst wysrodkowany w poziomie na cx, w podanej skali. */
    public static void centeredText(GuiGraphics graphics, String text, int cx, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        float width = NenkoFont.width(mc.font, text) * scale;
        text(graphics, text, Math.round(cx - width / 2f), y, scale, color);
    }

    /** Mieszanie dwoch kolorow ARGB (t = 0..1). */
    public static int lerpColor(int from, int to, float t) {
        int a = (int) (((from >>> 24) & 0xFF) * (1 - t) + ((to >>> 24) & 0xFF) * t);
        int r = (int) (((from >>> 16) & 0xFF) * (1 - t) + ((to >>> 16) & 0xFF) * t);
        int g = (int) (((from >>> 8) & 0xFF) * (1 - t) + ((to >>> 8) & 0xFF) * t);
        int b = (int) ((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Ramka wokol elementu (zaokraglona), kolor dobierany do najblizszego gotowego obrazka. */
    public static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        Skin skin = color == Theme.ACCENT ? FRAME_ACCENT : (color == Theme.ACCENT_SOFT ? FRAME_SOFT : FRAME_WHITE);
        draw9(graphics, skin, x, y, w, h);
    }

    /** Przycisk: zaokraglony prostokat z wysrodkowanym tekstem. */
    public static void button(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean hovered) {
        draw9(graphics, hovered ? BTN_HOVER : BTN, x, y, w, h);
        draw9(graphics, hovered ? BTN_O_HOVER : BTN_O, x, y, w, h);
        Minecraft mc = Minecraft.getInstance();
        if (!iconText(graphics, label, x, y, w, h, 1f, Theme.TEXT)) {
            NenkoFont.draw(graphics, mc.font, label, x + (w - NenkoFont.width(mc.font, label)) / 2, y + (h - 8) / 2,
                    Theme.TEXT);
        }
    }

    /** Przycisk niszczacy (usuwanie): po najechaniu podswietla sie na czerwono. */
    public static void dangerButton(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean hovered) {
        if (!hovered) {
            button(graphics, x, y, w, h, label, false);
            return;
        }
        draw9Tinted(graphics, HUD_TINT, x, y, w, h, 0xFFC83232);
        draw9Tinted(graphics, BTN_O_HOVER, x, y, w, h, 0xFFFF6A6A);
        Minecraft mc = Minecraft.getInstance();
        if (!iconText(graphics, label, x, y, w, h, 1f, 0xFFFFFFFF)) {
            NenkoFont.draw(graphics, mc.font, label, x + (w - NenkoFont.width(mc.font, label)) / 2, y + (h - 8) / 2,
                    0xFFFFFFFF);
        }
    }

    /** Przelacznik (pigulka z okraglym suwakiem); w = 40 i h = 14 to rozmiar, dla ktorego jest narysowany. */
    public static void toggle(GuiGraphics graphics, int x, int y, int w, int h, boolean on) {
        draw9(graphics, on ? TRACK_ON : TRACK_OFF, x, y, w, h);
        int knob = h - 4;
        int knobX = on ? x + w - knob - 2 : x + 2;
        draw9(graphics, KNOB, knobX, y + 2, knob, knob);
    }

    /** Skraca tekst do podanej szerokosci i dopisuje "..." gdy sie nie miesci. */
    public static String ellipsize(net.minecraft.client.gui.Font font, String text, int maxW) {
        if (NenkoFont.width(font, text) <= maxW) {
            return text;
        }
        String shown = text;
        while (shown.length() > 1 && NenkoFont.width(font, shown + "...") > maxW) {
            shown = shown.substring(0, shown.length() - 1);
        }
        return shown + "...";
    }
}
