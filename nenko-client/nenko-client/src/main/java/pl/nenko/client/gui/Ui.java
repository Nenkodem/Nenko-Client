package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Theme;

import java.util.HashMap;
import java.util.Map;

/**
 * Pomocnicze funkcje do rysowania menu. Zaokraglone ksztalty i ikony sa rysowane w prawdziwych
 * pikselach ekranu (niezaleznie od skali GUI) z wygladzonymi brzegami, dzieki czemu nie sa "pikselowe".
 * Czcionka zostaje ta z Minecrafta.
 */
public final class Ui {
    private static final Map<Integer, float[][]> CORNERS = new HashMap<>();

    private Ui() {
    }

    /** Rysowanie w pikselach ekranu: W x H pikseli, f = ile pikseli ekranu to jedna jednostka GUI. */
    public interface Drawer {
        void draw(GuiGraphics graphics, int w, int h, float f);
    }

    /** Przelicznik: piksele ekranu na jedna jednostke biezacego ukladu (skala GUI * skala elementu). */
    private static float factor(GuiGraphics graphics) {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        float f = (float) (gui * Math.abs(graphics.pose().m00()));
        return Math.max(0.5f, f);
    }

    /** Wykonuje rysowanie w pikselach ekranu w prostokacie (x, y, w, h) podanym w jednostkach GUI. */
    public static void inPixels(GuiGraphics graphics, float x, float y, float w, float h, Drawer drawer) {
        float f = factor(graphics);
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(1f / f, 1f / f);
        drawer.draw(graphics, Math.max(1, Math.round(w * f)), Math.max(1, Math.round(h * f)), f);
        graphics.pose().popMatrix();
    }

    public static boolean inRect(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Rysuje tekst od lewej strony x, w podanej skali. */
    public static void text(GuiGraphics graphics, String text, int x, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        graphics.drawString(mc.font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    /** Rysuje tekst wysrodkowany w poziomie na cx, w podanej skali. */
    public static void centeredText(GuiGraphics graphics, String text, int cx, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        float width = mc.font.width(text) * scale;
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

    /** Mnozy przezroczystosc koloru ARGB przez wspolczynnik 0..1. */
    public static int scaleAlpha(int color, float k) {
        int a = Math.round(((color >>> 24) & 0xFF) * Math.max(0f, Math.min(1f, k)));
        return (a << 24) | (color & 0xFFFFFF);
    }

    /** Pokrycie pikseli w lewym gornym rogu o promieniu r (wygladzony luk). */
    private static float[][] corner(int r) {
        return CORNERS.computeIfAbsent(r, radius -> {
            float[][] cov = new float[radius][radius];
            for (int dy = 0; dy < radius; dy++) {
                for (int c = 0; c < radius; c++) {
                    double dx = radius - c - 0.5;
                    double ddy = radius - dy - 0.5;
                    double d = Math.sqrt(dx * dx + ddy * ddy) - radius;
                    cov[dy][c] = (float) Math.max(0.0, Math.min(1.0, 0.5 - d));
                }
            }
            return cov;
        });
    }

    /** Zaokraglony prostokat jednym kolorem. */
    public static void roundRect(GuiGraphics graphics, float x, float y, float w, float h, float radius, int color) {
        roundGradient(graphics, x, y, w, h, radius, color, color);
    }

    /** Zaokraglony prostokat z pionowym gradientem. */
    public static void roundGradient(GuiGraphics graphics, float x, float y, float w, float h, float radius,
                                     int top, int bottom) {
        inPixels(graphics, x, y, w, h, (g, pw, ph, f) -> {
            int r = Math.min(Math.round(radius * f), Math.min(pw, ph) / 2);
            float[][] cov = r > 0 ? corner(r) : null;
            int runStart = -1;
            int runColor = 0;
            for (int row = 0; row <= ph; row++) {
                boolean inCorner = row < r || row >= ph - r;
                int color = row < ph ? lerpColor(top, bottom, ph <= 1 ? 0f : Math.round(row * 48f / ph) / 48f) : 0;
                // scalanie kolejnych wierszy o tym samym kolorze (poza rogami)
                if (runStart >= 0 && (row == ph || inCorner || color != runColor)) {
                    g.fill(0, runStart, pw, row, runColor);
                    runStart = -1;
                }
                if (row == ph) {
                    break;
                }
                if (!inCorner) {
                    if (runStart < 0) {
                        runStart = row;
                        runColor = color;
                    }
                    continue;
                }
                float[] c = cov[row < r ? row : ph - 1 - row];
                int full = r;
                for (int i = 0; i < r; i++) {
                    if (c[i] >= 0.99f) {
                        full = i;
                        break;
                    }
                }
                if (full < pw - full) {
                    g.fill(full, row, pw - full, row + 1, color);
                }
                for (int i = 0; i < full; i++) {
                    if (c[i] <= 0.01f) {
                        continue;
                    }
                    int col = scaleAlpha(color, c[i]);
                    g.fill(i, row, i + 1, row + 1, col);
                    g.fill(pw - 1 - i, row, pw - i, row + 1, col);
                }
            }
        });
    }

    /** Zaokraglona ramka o grubosci ok. 1 jednostki. */
    public static void roundOutline(GuiGraphics graphics, float x, float y, float w, float h, float radius, int color) {
        inPixels(graphics, x, y, w, h, (g, pw, ph, f) -> {
            int r = Math.min(Math.round(radius * f), Math.min(pw, ph) / 2);
            int t = Math.max(1, Math.round(f * 0.75f));
            // proste krawedzie
            g.fill(r, 0, pw - r, t, color);
            g.fill(r, ph - t, pw - r, ph, color);
            g.fill(0, r, t, ph - r, color);
            g.fill(pw - t, r, pw, ph - r, color);
            if (r <= 0) {
                return;
            }
            float[][] outer = corner(r);
            int ri = r - t;
            float[][] inner = ri > 0 ? corner(ri) : null;
            for (int dy = 0; dy < r; dy++) {
                for (int c = 0; c < r; c++) {
                    float co = outer[dy][c];
                    float ci;
                    if (c < t || dy < t) {
                        ci = 0f;
                    } else {
                        int ic = c - t;
                        int idy = dy - t;
                        ci = (ri <= 0 || ic >= ri || idy >= ri) ? 1f : inner[idy][ic];
                    }
                    float ring = co - ci;
                    if (ring <= 0.01f) {
                        continue;
                    }
                    int col = scaleAlpha(color, ring);
                    g.fill(c, dy, c + 1, dy + 1, col);
                    g.fill(pw - 1 - c, dy, pw - c, dy + 1, col);
                    g.fill(c, ph - 1 - dy, c + 1, ph - dy, col);
                    g.fill(pw - 1 - c, ph - 1 - dy, pw - c, ph - dy, col);
                }
            }
        });
    }

    /** Ramka (zaokraglona). */
    public static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        roundOutline(graphics, x, y, w, h, 4f, color);
    }

    /** Przycisk: zaokraglony prostokat z wysrodkowanym tekstem. */
    public static void button(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean hovered) {
        roundRect(graphics, x, y, w, h, 5f, hovered ? Theme.ACCENT_DARK : Theme.PANEL_LIGHT);
        roundOutline(graphics, x, y, w, h, 5f, hovered ? Theme.ACCENT : Theme.ACCENT_DARK);
        Minecraft mc = Minecraft.getInstance();
        graphics.drawString(mc.font, label, x + (w - mc.font.width(label)) / 2, y + (h - 8) / 2, Theme.TEXT);
    }

    /** Przelacznik (pigulka z okraglym suwakiem). */
    public static void toggle(GuiGraphics graphics, int x, int y, int w, int h, boolean on) {
        roundRect(graphics, x, y, w, h, h / 2f, on ? Theme.ACCENT : Theme.OFF);
        int knob = h - 4;
        int knobX = on ? x + w - knob - 2 : x + 2;
        roundRect(graphics, knobX, y + 2, knob, knob, knob / 2f, Theme.TEXT);
    }

    /** Pionowy gradient na caly prostokat (bez zaokraglenia). */
    public static void gradient(GuiGraphics graphics, int x, int y, int w, int h, int top, int bottom) {
        roundGradient(graphics, x, y, w, h, 0f, top, bottom);
    }
}
