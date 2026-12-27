package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import pl.nenko.client.gui.Ui;

import java.util.ArrayList;
import java.util.List;

/** Male powiadomienia w prawym dolnym rogu (np. "Kasia is online"). */
public final class Toasts {
    private static final long LIFE_MS = 5000;
    private static final long FADE_MS = 300;
    private static final int H = 24;

    private static final class Toast {
        final String text;
        final String uuid;
        final String name;
        String title;
        boolean global;
        boolean message;
        List<String> lines;
        long shownAt;

        Toast(String text, String uuid, String name) {
            this.text = text;
            this.uuid = uuid;
            this.name = name;
        }
    }

    private static final List<Toast> LIST = new ArrayList<>();

    private Toasts() {
    }

    public static void push(String text) {
        synchronized (LIST) {
            if (LIST.size() < 5) {
                LIST.add(new Toast(text, null, null));
            }
        }
    }

    /** Powiadomienie z naglowkiem (dwie linie), np. lista funkcji wylaczonych przez serwer. */
    public static void push(String title, String text, boolean titled) {
        synchronized (LIST) {
            Toast t = new Toast(text, null, null);
            t.title = title;
            if (LIST.size() < 5) {
                LIST.add(t);
            }
        }
    }

    /** Wiadomosc od gracza: glowa, potem "Nick: wiadomosc". */
    public static void pushMessage(String uuid, String name, String text) {
        synchronized (LIST) {
            if (LIST.size() < 5) {
                Toast t = new Toast(text, uuid, name);
                t.message = true;
                LIST.add(t);
            }
        }
    }

    /** Powiadomienie o graczu: glowa, potem "Nick is online" itp. (za dlugie konczy sie na "..."). */
    public static void push(String uuid, String name, String text) {
        synchronized (LIST) {
            if (LIST.size() < 5) {
                LIST.add(new Toast(text, uuid, name));
            }
        }
    }

    /** Globalna wiadomosc od wlasciciela: zlota, z naglowkiem "Nenko", zawijana, dluzej widoczna. */
    public static void pushGlobal(String text) {
        synchronized (LIST) {
            Toast t = new Toast(text, null, null);
            t.global = true;
            t.title = Lang.t("Message from Nenko");
            LIST.add(t);
        }
    }

    private static List<String> wrap(net.minecraft.client.gui.Font font, String text, int maxW) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = cur.length() == 0 ? word : cur + " " + word;
            if (font.width(next) > maxW && cur.length() > 0) {
                out.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(next);
            }
            while (font.width(cur.toString()) > maxW && cur.length() > 1) {
                int cut = cur.length() - 1;
                while (cut > 1 && font.width(cur.substring(0, cut)) > maxW) {
                    cut--;
                }
                out.add(cur.substring(0, cut));
                cur = new StringBuilder(cur.substring(cut));
            }
        }
        if (cur.length() > 0) {
            out.add(cur.toString());
        }
        if (out.size() > 5) {
            out = new ArrayList<>(out.subList(0, 5));
            out.set(4, Ui.ellipsize(font, out.get(4) + "...", maxW));
        }
        return out;
    }

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        synchronized (LIST) {
            LIST.removeIf(t -> t.shownAt != 0 && now - t.shownAt > (t.global ? LIFE_MS + 6000 : (t.title != null ? LIFE_MS + 3000 : LIFE_MS)));
            int y = graphics.guiHeight() - 8;
            float progress = ReplayRecorder.saveProgress();
            if (progress >= 0) {
                String title = Lang.t("Replay");
                String line = Lang.t("Saving replay") + " " + Math.round(progress * 100) + "%";
                int w = Math.max(mc.font.width(title), mc.font.width(line)) + 18;
                int h = H + 16;
                int x = graphics.guiWidth() - w - 8;
                y -= h;
                Ui.draw9(graphics, Ui.PANEL, x, y, w, h);
                Ui.draw9(graphics, Ui.PANEL_O, x, y, w, h);
                graphics.drawString(mc.font, title, x + 9, y + 6, Theme.ACCENT);
                graphics.drawString(mc.font, line, x + 9, y + 19, Theme.TEXT);
                graphics.fill(x + 9, y + h - 8, x + w - 9, y + h - 5, 0xFF2A2A30);
                graphics.fill(x + 9, y + h - 8, x + 9 + Math.round((w - 18) * progress), y + h - 5, Theme.ACCENT);
                y -= 4;
            }
            for (int i = LIST.size() - 1; i >= 0; i--) {
                Toast t = LIST.get(i);
                if (t.shownAt == 0) {
                    t.shownAt = now;
                }
                if (t.global) {
                    int maxText = Math.min(260, graphics.guiWidth() / 2);
                    if (t.lines == null) {
                        t.lines = wrap(mc.font, t.text, maxText);
                    }
                    int gw = mc.font.width(t.title);
                    for (String l : t.lines) {
                        gw = Math.max(gw, mc.font.width(l));
                    }
                    gw += 24;
                    int gh = 20 + t.lines.size() * 11 + 4;
                    long gage = now - t.shownAt;
                    float gin = Math.min(1f, gage / (float) FADE_MS);
                    int gslide = Math.round((1 - gin) * (1 - gin) * (gw + 10));
                    int gx = graphics.guiWidth() - gw - 8 + gslide;
                    y -= gh;
                    Ui.draw9(graphics, Ui.PANEL, gx, y, gw, gh);
                    Ui.draw9(graphics, Ui.PANEL_O, gx, y, gw, gh);
                    graphics.fill(gx + 3, y + 5, gx + 6, y + gh - 5, 0xFFFFC040);
                    graphics.drawString(mc.font, t.title, gx + 12, y + 6, 0xFFFFC040);
                    for (int li = 0; li < t.lines.size(); li++) {
                        graphics.drawString(mc.font, t.lines.get(li), gx + 12, y + 19 + li * 11, Theme.TEXT);
                    }
                    y -= 4;
                    continue;
                }
                boolean head = t.uuid != null;
                boolean titled = t.title != null;
                int h = titled ? H + 12 : H;
                String full = head ? t.name + (t.message ? ": " : " ") + t.text : t.text;
                int maxText = Math.min(titled ? 260 : 230, graphics.guiWidth() / 2);
                String shown = pl.nenko.client.gui.Ui.ellipsize(mc.font, full, maxText);
                Component line = Component.literal(shown);
                int w = Math.max(mc.font.width(line), titled ? mc.font.width(t.title) : 0) + 18 + (head ? 20 : 0);
                long age = now - t.shownAt;
                // wjazd z prawej na starcie
                float in = Math.min(1f, age / (float) FADE_MS);
                int slide = Math.round((1 - in) * (1 - in) * (w + 10));
                int x = graphics.guiWidth() - w - 8 + slide;
                y -= h;
                Ui.draw9(graphics, Ui.PANEL, x, y, w, h);
                Ui.draw9(graphics, Ui.PANEL_O, x, y, w, h);
                int tx = x + 9;
                if (head) {
                    pl.nenko.client.gui.ChatImages.head(graphics, t.uuid, t.name, x + 6, y + 4, 16);
                    tx += 20;
                }
                if (titled) {
                    graphics.drawString(mc.font, t.title, tx, y + 6, Theme.ACCENT);
                    graphics.drawString(mc.font, line, tx, y + 19, Theme.TEXT);
                } else {
                    graphics.drawString(mc.font, line, tx, y + (H - 8) / 2, Theme.TEXT);
                }
                y -= 4;
            }
        }
    }
}
