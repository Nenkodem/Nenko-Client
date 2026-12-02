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

    /** Maksymalna liczba "wirtualnych pikseli" na jednostke GUI (mniej = mniej elementow do narysowania = plynniej). */
    private static final float MAX_DETAIL = 1.5f;

    /** Przelicznik: wirtualne piksele na jedna jednostke biezacego ukladu (skala GUI * skala elementu, z limitem). */
    private static float factor(GuiGraphics graphics, float cap) {
        double gui = Minecraft.getInstance().getWindow().getGuiScale();
        float f = (float) (gui * Math.abs(graphics.pose().m00()));
        return Math.max(0.5f, Math.min(cap, f));
    }

    /** Wykonuje rysowanie w wirtualnych pikselach w prostokacie (x, y, w, h) podanym w jednostkach GUI. */
    public static void inPixels(GuiGraphics graphics, float x, float y, float w, float h, Drawer drawer) {
        inPixels(graphics, x, y, w, h, MAX_DETAIL, drawer);
    }

    public static void inPixels(GuiGraphics graphics, float x, float y, float w, float h, float cap, Drawer drawer) {
        float f = factor(graphics, cap);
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

    /** Zaokraglony prostokat jednym kolorem (z wygladzonymi rogami). */
    public static void roundRect(GuiGraphics graphics, float x, float y, float w, float h, float radius, int color) {
        roundGradient(graphics, x, y, w, h, radius, color, color, true);
    }

    /** Jak roundRect, ale bez wygladzania rogow - rysuje duzo mniej elementow (do HUD w grze). */
    public static void roundRectFast(GuiGraphics graphics, float x, float y, float w, float h, float radius, int color) {
        roundGradient(graphics, x, y, w, h, radius, color, color, false);
    }

    /** Zaokraglony prostokat z pionowym gradientem. */
    public static void roundGradient(GuiGraphics graphics, float x, float y, float w, float h, float radius,
                                     int top, int bottom) {
        roundGradient(graphics, x, y, w, h, radius, top, bottom, true);
    }

    private static void roundGradient(GuiGraphics graphics, float x, float y, float w, float h, float radius,
                                      int top, int bottom, boolean aa) {
        inPixels(graphics, x, y, w, h, (g, pw, ph, f) -> {
            int r = Math.min(Math.round(radius * f), Math.min(pw, ph) / 2);
            float[][] cov = r > 0 ? corner(r) : null;
            int runStart = 0;
            int curP = 0;
            int curFull = 0;
            int curQ = 0;
            int curColor = 0;
            for (int row = 0; row <= ph; row++) {
                int p = 0;
                int full = 0;
                int q = 0;
                int color = 0;
                if (row < ph) {
                    color = lerpColor(top, bottom, ph <= 1 ? 0f : Math.round(row * 24f / ph) / 24f);
                    if (row < r || row >= ph - r) {
                        float[] c = cov[row < r ? row : ph - 1 - row];
                        full = r;
                        for (int i = 0; i < r; i++) {
                            if (c[i] >= (aa ? 0.99f : 0.5f)) {
                                full = i;
                                break;
                            }
                        }
                        p = full;
                        if (aa) {
                            for (int i = 0; i < full; i++) {
                                if (c[i] > 0.02f) {
                                    p = i;
                                    break;
                                }
                            }
                            if (full > p) {
                                float sum = 0f;
                                for (int i = p; i < full; i++) {
                                    sum += c[i];
                                }
                                q = Math.round(sum / (full - p) * 8f);
                            }
                        }
                    }
                }
                boolean same = row < ph && p == curP && full == curFull && q == curQ
                        && color == curColor;
                if (row > 0 && (row == ph || !same)) {
                    flushRow(g, pw, runStart, row, curP, curFull, curQ, curColor);
                }
                if (row == ph) {
                    break;
                }
                if (row == 0 || !same) {
                    runStart = row;
                    curP = p;
                    curFull = full;
                    curQ = q;
                    curColor = color;
                }
            }
        });
    }

    private static void flushRow(GuiGraphics g, int pw, int y0, int y1, int p, int full, int q, int color) {
        if (pw - full > full) {
            g.fill(full, y0, pw - full, y1, color);
        }
        if (full > p && q > 0) {
            int pc = scaleAlpha(color, q / 8f);
            g.fill(p, y0, full, y1, pc);
            g.fill(pw - full, y0, pw - p, y1, pc);
        }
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
                int a = -1;
                int b = -1;
                float sum = 0f;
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
                    if (ring > 0.05f) {
                        if (a < 0) {
                            a = c;
                        }
                        b = c + 1;
                        sum += ring;
                    }
                }
                if (a < 0) {
                    continue;
                }
                int col = scaleAlpha(color, sum / (b - a));
                g.fill(a, dy, b, dy + 1, col);
                g.fill(pw - b, dy, pw - a, dy + 1, col);
                g.fill(a, ph - 1 - dy, b, ph - dy, col);
                g.fill(pw - b, ph - 1 - dy, pw - a, ph - dy, col);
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
        roundRectFast(graphics, x, y, w, h, h / 2f, on ? Theme.ACCENT : Theme.OFF);
        int knob = h - 4;
        int knobX = on ? x + w - knob - 2 : x + 2;
        roundRectFast(graphics, knobX, y + 2, knob, knob, knob / 2f, Theme.TEXT);
    }

    /** Pionowy gradient na caly prostokat (bez zaokraglenia). */
    public static void gradient(GuiGraphics graphics, int x, int y, int w, int h, int top, int bottom) {
        roundGradient(graphics, x, y, w, h, 0f, top, bottom, false);
    }
}
