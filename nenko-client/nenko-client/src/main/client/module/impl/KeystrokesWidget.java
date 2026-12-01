package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Items;
import pl.nenko.client.module.HudWidget;

/** Pokazuje W A S D, LMB, RMB i spacje. */
public class KeystrokesWidget extends HudWidget {
    private static final int KEY = 20;
    private static final int GAP = 2;
    private static final int WIDTH = KEY * 3 + GAP * 2;
    private static final int HEIGHT = KEY * 4 + GAP * 3;

    public KeystrokesWidget(int x, int y) {
        super("keystrokes", "Klawisze", Items.LEVER, true, x, y);
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    private void key(GuiGraphics graphics, int x, int y, int width, String label, boolean down) {
        graphics.fill(x, y, x + width, y + KEY, down ? 0xCCB26BFF : 0x99000000);
        graphics.fill(x, y, x + width, y + 1, 0xFFB26BFF);
        int textX = x + (width - mc.font.width(label)) / 2;
        graphics.drawString(mc.font, label, textX, y + (KEY - 8) / 2, 0xFFFFFFFF);
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        int step = KEY + GAP;
        key(graphics, step, 0, KEY, "W", mc.options.keyUp.isDown());
        key(graphics, 0, step, KEY, "A", mc.options.keyLeft.isDown());
        key(graphics, step, step, KEY, "S", mc.options.keyDown.isDown());
        key(graphics, step * 2, step, KEY, "D", mc.options.keyRight.isDown());

        int half = (WIDTH - GAP) / 2;
        key(graphics, 0, step * 2, half, "LMB", mc.mouseHandler.isLeftPressed());
        key(graphics, half + GAP, step * 2, half, "RMB", mc.mouseHandler.isRightPressed());

        key(graphics, 0, step * 3, WIDTH, "SPACE", mc.options.keyJump.isDown());
    }
}
