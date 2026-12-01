package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Items;

import java.util.ArrayDeque;
import java.util.Deque;

/** Licznik klikniec na sekunde (lewy przycisk myszy). */
public class CpsWidget extends TextWidget {
    private static final Deque<Long> CLICKS = new ArrayDeque<>();
    private static boolean wasLeftDown;

    public CpsWidget(int x, int y) {
        super("cps", "CPS", Items.IRON_SWORD, true, x, y, CpsWidget::label);
    }

    private static int cps() {
        long now = System.currentTimeMillis();
        while (!CLICKS.isEmpty() && now - CLICKS.peekFirst() > 1000L) {
            CLICKS.pollFirst();
        }
        return CLICKS.size();
    }

    private static String label() {
        return "CPS: " + cps();
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        // wykrywanie klikniec co klatke (dokladniej niz co tick)
        boolean leftDown = mc.mouseHandler.isLeftPressed();
        if (leftDown && !wasLeftDown) {
            CLICKS.addLast(System.currentTimeMillis());
        }
        wasLeftDown = leftDown;
        super.drawContent(graphics);
    }
}
