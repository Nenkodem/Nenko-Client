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
        long shownAt;

        Toast(String text) {
            this.text = text;
        }
    }

    private static final List<Toast> LIST = new ArrayList<>();

    private Toasts() {
    }

    public static void push(String text) {
        synchronized (LIST) {
            if (LIST.size() < 5) {
                LIST.add(new Toast(text));
            }
        }
    }

    public static void render(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        synchronized (LIST) {
            LIST.removeIf(t -> t.shownAt != 0 && now - t.shownAt > LIFE_MS);
            int y = graphics.guiHeight() - 8;
            for (int i = LIST.size() - 1; i >= 0; i--) {
                Toast t = LIST.get(i);
                if (t.shownAt == 0) {
                    t.shownAt = now;
                }
                Component line = Component.empty().append(NenkoNet.badge()).append(Component.literal(t.text));
                int w = mc.font.width(line) + 18;
                long age = now - t.shownAt;
                // wjazd z prawej na starcie
                float in = Math.min(1f, age / (float) FADE_MS);
                int slide = Math.round((1 - in) * (1 - in) * (w + 10));
                int x = graphics.guiWidth() - w - 8 + slide;
                y -= H;
                Ui.draw9(graphics, Ui.PANEL, x, y, w, H);
                Ui.draw9(graphics, Ui.PANEL_O, x, y, w, H);
                graphics.drawString(mc.font, line, x + 9, y + (H - 8) / 2, Theme.TEXT);
                y -= 4;
            }
        }
    }
}
