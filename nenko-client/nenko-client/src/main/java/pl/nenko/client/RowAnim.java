package pl.nenko.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;

import java.util.HashMap;
import java.util.Map;

/**
 * Plynne przeciaganie wierszy (serwery i paczki zasobow): przeciagany wiersz jedzie za myszka i jest rysowany
 * na wierzchu, a pozostale plynnie przesuwaja sie na nowe miejsca. Dziala tylko w trakcie przeciagania.
 */
public final class RowAnim {
    /** Klucz wiersza -> {pozycja Y na ekranie, czas ostatniej klatki}. */
    private static final Map<Object, double[]> ROWS = new HashMap<>();
    private static Object held;
    private static Object dragging;
    private static double pressY;
    private static double grab = Double.NaN;
    private static long until;

    private static Runnable deferred;
    private static int boxLeft;
    private static int boxTop;
    private static int boxWidth;
    private static int boxHeight;
    private static float boxOffset;
    private static boolean flushing;
    private static boolean pushed;

    private RowAnim() {
    }

    public static void press(Object key, double mouseY) {
        ROWS.clear();
        held = key;
        dragging = null;
        pressY = mouseY;
        grab = Double.NaN;
        until = Long.MAX_VALUE;
    }

    public static void drag() {
        dragging = held;
    }

    public static void release() {
        if (held == null) {
            return;
        }
        held = null;
        dragging = null;
        until = System.nanoTime() + 300_000_000L;
    }

    private static Object keyOf(Object entry) {
        if (entry instanceof ServerSelectionList.OnlineServerEntry server) {
            return server.getServerData();
        }
        if (entry instanceof TransferableSelectionList.PackEntry pack) {
            return pack.getPackId();
        }
        return null;
    }

    /** Przed narysowaniem wiersza. false = nie rysuj teraz (przeciagany wiersz rysuje flush na wierzchu). */
    public static boolean begin(GuiGraphics graphics, Object entry, int left, int top, int width, int height, int mouseY, Runnable redraw) {
        if (flushing) {
            return true;
        }
        long now = System.nanoTime();
        if (now >= until) {
            if (!ROWS.isEmpty()) {
                ROWS.clear();
            }
            return true;
        }
        Object key = keyOf(entry);
        if (key == null) {
            return true;
        }
        double[] row = ROWS.get(key);
        if (row == null) {
            row = new double[] {top, now};
            ROWS.put(key, row);
        }
        if (Double.isNaN(grab) && key.equals(held)) {
            grab = pressY - top;
        }
        boolean isDragged = key.equals(dragging);
        if (isDragged) {
            row[0] = mouseY - grab;
        } else {
            double seconds = (now - row[1]) / 1.0e9;
            row[0] += (top - row[0]) * (1 - Math.exp(-seconds * 18));
            if (Math.abs(top - row[0]) < 0.5) {
                row[0] = top;
            }
        }
        row[1] = now;
        float offset = (float) Math.round(row[0] - top);
        if (isDragged) {
            deferred = redraw;
            boxLeft = left;
            boxTop = top + (int) offset;
            boxWidth = width;
            boxHeight = height;
            boxOffset = offset;
            return false;
        }
        push(graphics, offset);
        pushed = true;
        return true;
    }

    /** Po narysowaniu wiersza. */
    public static void end(GuiGraphics graphics) {
        if (pushed) {
            pushed = false;
            pop(graphics);
        }
    }

    /** Po narysowaniu calej listy: przeciagany wiersz na wierzchu, na wlasnym tle. */
    public static void flush(GuiGraphics graphics) {
        Runnable redraw = deferred;
        if (redraw == null) {
            return;
        }
        deferred = null;
        Compat.overlayBegin(graphics);
        graphics.fill(boxLeft - 3, boxTop - 3, boxLeft + boxWidth + 3, boxTop + boxHeight + 3, 0xFF8A8A8A);
        graphics.fill(boxLeft - 2, boxTop - 2, boxLeft + boxWidth + 2, boxTop + boxHeight + 2, 0xFF202020);
        push(graphics, boxOffset);
        flushing = true;
        try {
            redraw.run();
        } finally {
            flushing = false;
            pop(graphics);
            Compat.overlayEnd(graphics);
        }
    }

    private static void push(GuiGraphics graphics, float offset) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(0f, offset);
    }

    private static void pop(GuiGraphics graphics) {
        graphics.pose().popMatrix();
    }
}
