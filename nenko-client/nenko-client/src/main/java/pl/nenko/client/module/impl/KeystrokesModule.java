package pl.nenko.client.module.impl;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.module.Module;

/** Pokazuje W A S D, spacje i przyciski myszy. */
public class KeystrokesModule extends Module {
    private static final int SIZE = 20;
    private static final int GAP = 2;

    public KeystrokesModule() {
        super("Keystrokes", "Pokazuje wcisniete klawisze WASD i spacje", true);
    }

    private void key(GuiGraphics g, int x, int y, int w, String label, KeyMapping mapping) {
        boolean down = mapping.isDown();
        int bg = down ? 0xAAB26BFF : 0x80000000;
        g.fill(x, y, x + w, y + SIZE, bg);
        int textX = x + (w - mc.font.width(label)) / 2;
        g.drawString(mc.font, label, textX, y + 6, 0xFFFFFFFF);
    }

    @Override
    public void onHud(GuiGraphics graphics) {
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        int screenH = graphics.guiHeight();
        int baseX = 6;
        int baseY = screenH - (SIZE * 3 + GAP * 2) - 6;

        key(graphics, baseX + SIZE + GAP, baseY, SIZE, "W", mc.options.keyUp);
        key(graphics, baseX, baseY + SIZE + GAP, SIZE, "A", mc.options.keyLeft);
        key(graphics, baseX + SIZE + GAP, baseY + SIZE + GAP, SIZE, "S", mc.options.keyDown);
        key(graphics, baseX + (SIZE + GAP) * 2, baseY + SIZE + GAP, SIZE, "D", mc.options.keyRight);
        key(graphics, baseX, baseY + (SIZE + GAP) * 2, SIZE * 3 + GAP * 2, "SPACE", mc.options.keyJump);
    }
}
