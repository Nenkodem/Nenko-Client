package pl.nenko.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Emotes;

/** Osiem kafelkow emotek w kole; uzywane przez kolo w grze i wybor miejsca w kosmetykach. */
final class EmoteRing {
    static final int SLOTS = 8;

    private final int cx;
    private final int cy;
    final int size;
    private final float radius;

    /** span = wysokosc/szerokosc, w ktorej ma sie zmiescic cale kolo. */
    EmoteRing(int cx, int cy, int span) {
        this.cx = cx;
        this.cy = cy;
        this.size = Math.round(span * 136f / 540f);
        this.radius = span * 196f / 540f;
    }

    int x(int i) {
        return cx + Math.round((float) Math.sin(i * Math.PI / 4) * radius) - size / 2;
    }

    int y(int i) {
        return cy - Math.round((float) Math.cos(i * Math.PI / 4) * radius) - size / 2;
    }

    /** Slot wskazywany kierunkiem od srodka (0 = gora, dalej zgodnie z zegarem); -1 = sam srodek. */
    int directionAt(double mouseX, double mouseY) {
        double dx = mouseX - cx;
        double dy = mouseY - cy;
        double dead = radius * 0.3;
        if (dx * dx + dy * dy < dead * dead) {
            return -1;
        }
        return Math.floorMod((int) Math.round(Math.atan2(dx, -dy) / (Math.PI / 4)), SLOTS);
    }

    /** Slot, nad ktorego kafelkiem jest mysz; -1 = zaden. */
    int tileAt(double mouseX, double mouseY) {
        for (int i = 0; i < SLOTS; i++) {
            if (Ui.inRect(mouseX, mouseY, x(i), y(i), size, size)) {
                return i;
            }
        }
        return -1;
    }

    /** Kafelki z klatkami; podswietlony rusza sie (since = od kiedy). */
    void draw(GuiGraphics graphics, int hovered, long since) {
        for (int i = 0; i < SLOTS; i++) {
            int x = x(i);
            int y = y(i);
            Ui.nenkoButton(graphics, x, y, size, size, "", i == hovered, false);
            Emotes.Emote emote = Emotes.inSlot(i);
            if (emote != null) {
                float time = i == hovered
                        ? ((System.nanoTime() - since) / 1.0e9f) % emote.seconds
                        : EmotePreview.still(emote);
                EmotePreview.draw(graphics, emote, time, x + size / 2f, y + size * 0.94f, EmotePreview.fit(size, size));
            }
        }
    }
}
