package pl.nenko.client.replay;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Icons;
import pl.nenko.client.Theme;

import java.util.ArrayList;
import java.util.List;

/** Kwadratowe przyciski Replay obok przyciskow menu pauzy; ikony rysujemy po wyrenderowaniu ekranu. */
public final class ReplayPauseUi {
    private record Entry(Button button, String icon) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();

    private ReplayPauseUi() {
    }

    public static void clear() {
        ENTRIES.clear();
    }

    public static Button make(int x, int y, String icon, String tip, Runnable action, boolean active) {
        Button b = Button.builder(Component.empty(), btn -> action.run())
                .bounds(x, y, 20, 20).tooltip(Tooltip.create(Component.literal(tip))).build();
        b.active = active;
        ENTRIES.add(new Entry(b, icon));
        return b;
    }

    public static void draw(GuiGraphics g) {
        for (Entry e : ENTRIES) {
            int x = e.button().getX();
            int y = e.button().getY();
            int color = e.button().active ? 0xFFFFFFFF : 0xFF707070;
            switch (e.icon()) {
                case "rec" -> circle(g, x + 10, y + 10, 5, e.button().active ? 0xFFFF5555 : color);
                case "pause" -> {
                    g.fill(x + 6, y + 5, x + 9, y + 15, color);
                    g.fill(x + 11, y + 5, x + 14, y + 15, color);
                }
                case "resume" -> {
                    for (int i = 0; i < 10; i++) {
                        int h = Math.min(i, 9 - i) + 1;
                        g.fill(x + 7 + i / 2, y + 10 - h / 2 - 1, x + 8 + i / 2, y + 10 + h / 2 + 1, color);
                    }
                }
                case "stop" -> g.fill(x + 6, y + 6, x + 14, y + 14, color);
                case "trash" -> Icons.drawUi(g, "trash", x + 3, y + 3, 14, color);
                case "list" -> Icons.draw(g, "replay", x + 3, y + 3, 14, Theme.TEXT);
                default -> {
                }
            }
        }
    }

    private static void circle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int half = (int) Math.round(Math.sqrt(r * r - dy * dy));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }
}
