package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import org.lwjgl.glfw.GLFW;


import java.util.ArrayDeque;
import java.util.Deque;

/** Licznik klikniec na sekunde (lewy przycisk myszy). */
public class CpsWidget extends TextWidget {
    private static final Deque<Long> CLICKS = new ArrayDeque<>();
    private static final Deque<Long> RIGHT_CLICKS = new ArrayDeque<>();
    private static boolean wasLeftDown;
    private static boolean wasRightDown;

    public CpsWidget(int x, int y) {
        super("cps", "CPS", false, x, y, CpsWidget::label);
        withTemplate("00 | 00 CPS");
    }

    private static int cps() {
        long now = System.currentTimeMillis();
        while (!CLICKS.isEmpty() && now - CLICKS.peekFirst() > 1000L) {
            CLICKS.pollFirst();
        }
        return CLICKS.size();
    }

    private static int rightCps() {
        long now = System.currentTimeMillis();
        while (!RIGHT_CLICKS.isEmpty() && now - RIGHT_CLICKS.peekFirst() > 1000L) {
            RIGHT_CLICKS.pollFirst();
        }
        return RIGHT_CLICKS.size();
    }

    private static String label() {
        return cps() + " | " + rightCps() + " CPS";
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        // wykrywanie klikniec co klatke (dokladniej niz co tick)
        long handle = pl.nenko.client.Compat.windowHandle(mc.getWindow());
        boolean leftDown = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (leftDown && !wasLeftDown) {
            CLICKS.addLast(System.currentTimeMillis());
        }
        wasLeftDown = leftDown;
        boolean rightDown = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (rightDown && !wasRightDown) {
            RIGHT_CLICKS.addLast(System.currentTimeMillis());
        }
        wasRightDown = rightDown;
        super.drawContent(graphics);
    }
}
