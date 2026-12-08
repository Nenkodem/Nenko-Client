package pl.nenko.client.replay;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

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
            PixelIcons.draw(g, e.icon(), e.button().getX(), e.button().getY(), 20, e.button().active);
        }
    }
}
