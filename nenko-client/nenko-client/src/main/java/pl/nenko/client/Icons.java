package pl.nenko.client;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.gui.Ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wlasne ikony rysowane kodem jako gladkie ksztalty (kola, linie, zaokraglone prostokaty),
 * a nie pikselowe obrazki. Sa wygladzane i ostre w kazdym rozmiarze.
 */
public final class Icons {
    /** Domyslny rozmiar ikony na HUD (w jednostkach GUI). */
    public static final int SIZE = 12;
    private static final float DESIGN = 24f;

    private interface Shape {
        /** Odleglosc ze znakiem od ksztaltu w jednostkach projektu (ujemna = wewnatrz). */
        float sd(float x, float y);
    }

    private static final Map<String, List<Shape>> ICONS = new HashMap<>();
    private static final Map<String, float[]> CACHE = new HashMap<>();

    // ---- prymitywy ----
    private static Shape disc(float cx, float cy, float r) {
        return (x, y) -> (float) Math.hypot(x - cx, y - cy) - r;
    }

    private static Shape ring(float cx, float cy, float r, float w) {
        return (x, y) -> Math.abs((float) Math.hypot(x - cx, y - cy) - r) - w / 2f;
    }

    private static Shape line(float x1, float y1, float x2, float y2, float w) {
        return (x, y) -> {
            float dx = x2 - x1;
            float dy = y2 - y1;
            float t = Math.max(0f, Math.min(1f, ((x - x1) * dx + (y - y1) * dy) / (dx * dx + dy * dy)));
            return (float) Math.hypot(x - (x1 + t * dx), y - (y1 + t * dy)) - w / 2f;
        };
    }

    private static Shape rrect(float x0, float y0, float w, float h, float r) {
        float cx = x0 + w / 2f;
        float cy = y0 + h / 2f;
        return (x, y) -> {
            float qx = Math.abs(x - cx) - w / 2f + r;
            float qy = Math.abs(y - cy) - h / 2f + r;
            return (float) Math.hypot(Math.max(qx, 0f), Math.max(qy, 0f)) + Math.min(Math.max(qx, qy), 0f) - r;
        };
    }

    private static Shape stroke(Shape shape, float w) {
        return (x, y) -> Math.abs(shape.sd(x, y)) - w / 2f;
    }

    private static Shape ellipseRing(float cx, float cy, float rx, float ry, float w) {
        float m = Math.min(rx, ry);
        return (x, y) -> {
            float d = (float) Math.hypot((x - cx) / rx, (y - cy) / ry);
            return Math.abs(d - 1f) * m - w / 2f;
        };
    }

    private static Shape arcTop(float cx, float cy, float r, float w) {
        Shape ring = ring(cx, cy, r, w);
        return (x, y) -> Math.max(ring.sd(x, y), y - cy);
    }

    private static Shape poly(float... p) {
        int n = p.length / 2;
        return (x, y) -> {
            float best = Float.MAX_VALUE;
            boolean inside = false;
            for (int i = 0, j = n - 1; i < n; j = i++) {
                float ax = p[i * 2];
                float ay = p[i * 2 + 1];
                float bx = p[j * 2];
                float by = p[j * 2 + 1];
                if ((ay > y) != (by > y) && x < (bx - ax) * (y - ay) / (by - ay) + ax) {
                    inside = !inside;
                }
                float dx = bx - ax;
                float dy = by - ay;
                float t = Math.max(0f, Math.min(1f, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
                best = Math.min(best, (float) Math.hypot(x - (ax + t * dx), y - (ay + t * dy)));
            }
            return inside ? -best : best;
        };
    }

    private static void icon(String id, Shape... shapes) {
        ICONS.put(id, List.of(shapes));
    }

    static {
        // FPS: zegar (luk + wskazowka)
        icon("fps", arcTop(12, 16, 9.5f, 2.6f), line(3, 16, 21, 16, 2.6f),
                line(12, 16, 17, 8.5f, 2.6f), disc(12, 16, 2.6f));
        // CPS: kursor myszy
        icon("cps", poly(6, 2.5f, 6, 19.5f, 10.5f, 15.5f, 13.5f, 22, 17, 20.5f, 14, 14, 19.5f, 14));
        // Ping: slupki zasiegu
        icon("ping", rrect(3, 15, 3.8f, 6, 1.6f), rrect(8.5f, 11, 3.8f, 10, 1.6f),
                rrect(14, 7, 3.8f, 14, 1.6f), rrect(19.5f, 3, 3.8f, 18, 1.6f));
        // Keystrokes: klawisze W A S D + spacja
        icon("keystrokes", rrect(8.5f, 2, 7, 7, 2), rrect(1, 10, 7, 7, 2), rrect(8.5f, 10, 7, 7, 2),
                rrect(16, 10, 7, 7, 2), rrect(3, 18.5f, 18, 3.5f, 1.7f));
        // Zoom: lupa z plusem
        icon("zoom", ring(10, 10, 7.5f, 2.6f), line(15.5f, 15.5f, 21.5f, 21.5f, 3.2f),
                line(6.8f, 10, 13.2f, 10, 2f), line(10, 6.8f, 10, 13.2f, 2f));
        // Fullbright: slonce
        List<Shape> sun = new ArrayList<>();
        sun.add(disc(12, 12, 5f));
        for (int k = 0; k < 8; k++) {
            double a = Math.PI * k / 4.0;
            float c = (float) Math.cos(a);
            float s = (float) Math.sin(a);
            sun.add(line(12 + c * 8f, 12 + s * 8f, 12 + c * 10.8f, 12 + s * 10.8f, 2.2f));
        }
        ICONS.put("fullbright", sun);
        // TNT: bomba z lontem
        icon("tnt", disc(11, 14, 8f), line(16, 8.5f, 19, 5.5f, 3.2f), disc(20.5f, 3.8f, 2.2f));
        // Freelook: oko
        icon("freelook", ellipseRing(12, 12, 10.5f, 6.5f, 2.4f), disc(12, 12, 3.4f));
        // Saturation: udko
        icon("saturation", disc(14.5f, 9.5f, 7.5f), line(9.5f, 14.5f, 5, 19, 3.4f),
                disc(3.6f, 18f, 2.2f), disc(6f, 20.6f, 2.2f));
        // Own Nametag: plakietka z nickiem
        icon("nametag", stroke(rrect(1.5f, 5, 21, 14, 4), 2.4f), line(6.5f, 10.5f, 17.5f, 10.5f, 2.2f),
                line(6.5f, 14.5f, 13, 14.5f, 2.2f));
    }

    private Icons() {
    }

    /** Pokrycie (0..1) kazdego piksela ikony o boku size, z cache. */
    private static float[] raster(String id, int size) {
        String key = id + ":" + size;
        float[] cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        float[] cov = new float[size * size];
        List<Shape> shapes = ICONS.get(id);
        if (shapes != null) {
            float unit = size / DESIGN; // pikseli na jednostke projektu
            for (int py = 0; py < size; py++) {
                for (int px = 0; px < size; px++) {
                    float x = (px + 0.5f) / unit;
                    float y = (py + 0.5f) / unit;
                    float best = 0f;
                    for (Shape shape : shapes) {
                        float c = Math.max(0f, Math.min(1f, 0.5f - shape.sd(x, y) * unit));
                        if (c > best) {
                            best = c;
                        }
                    }
                    cov[py * size + px] = best;
                }
            }
        }
        CACHE.put(key, cov);
        return cov;
    }

    /** Rysuje ikone modulu o podanym id w kwadracie o boku size (jednostki GUI). */
    public static void draw(GuiGraphics graphics, String id, int x, int y, int size, int color) {
        if (!ICONS.containsKey(id)) {
            return;
        }
        Ui.inPixels(graphics, x, y, size, size, 1.0f, (g, w, h, f) -> {
            int s = Math.min(w, h);
            float[] cov = raster(id, s);
            // otwarte prostokaty {start, end, poziom, y0}; identyczne w kolejnych wierszach lacza sie w jeden
            List<int[]> open = new ArrayList<>();
            for (int row = 0; row <= s; row++) {
                List<int[]> next = new ArrayList<>();
                if (row < s) {
                    int start = 0;
                    int level = Math.round(cov[row * s] * 4f);
                    for (int col = 1; col <= s; col++) {
                        int nl = col < s ? Math.round(cov[row * s + col] * 4f) : -1;
                        if (nl != level) {
                            if (level > 0) {
                                int[] match = null;
                                for (int[] o : open) {
                                    if (o[0] == start && o[1] == col && o[2] == level) {
                                        match = o;
                                        break;
                                    }
                                }
                                if (match != null) {
                                    open.remove(match);
                                    next.add(match);
                                } else {
                                    next.add(new int[]{start, col, level, row});
                                }
                            }
                            start = col;
                            level = nl;
                        }
                    }
                }
                for (int[] o : open) {
                    g.fill(o[0], o[3], o[1], row, Ui.scaleAlpha(color, o[2] / 4f));
                }
                open = next;
            }
        });
    }
}
