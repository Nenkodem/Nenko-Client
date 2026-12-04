package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Lang;
import pl.nenko.client.Theme;
import pl.nenko.client.gui.Ui;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.HudWidget;

/** Pokazuje W A S D, LMB, RMB i spacje. */
public class KeystrokesWidget extends HudWidget {
    private static final int KEY = 20;
    private static final int GAP = 2;
    private static final int WIDTH = KEY * 3 + GAP * 2;
    private static final int HEIGHT = KEY * 4 + GAP * 3;

    /** Kolory wcisnietego klawisza do wyboru. */
    private static final int[] PRESSED_PRESETS = {0xCC2ECC71, 0xCC55FFFF, 0xCC5599FF, 0xCCFF77FF, 0xCCFF5555,
            0xCCFFC832, 0xCCFFFFFF, 0xCC8A5CF6};

    private final ColorSetting pressedColor;

    public KeystrokesWidget(int x, int y) {
        super("keystrokes", "Keystrokes", false, x, y, 0.75f);
        addStyleSettings();
        pressedColor = addSetting(new ColorSetting("pressed", "Pressed color", PRESSED_PRESETS[0], PRESSED_PRESETS));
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
        if (down) {
            Ui.draw9Tinted(graphics, Ui.HUD_TINT, x, y, width, KEY, pressedColor.get());
        } else if (isBackgroundShown()) {
            Ui.draw9Tinted(graphics, Ui.HUD_TINT, x, y, width, KEY, getBackgroundColor());
        }
        int textX = x + (width - mc.font.width(label)) / 2;
        graphics.drawString(mc.font, label, textX, y + (KEY - 8) / 2, getStyledTextColor());
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        int step = KEY + GAP;
        key(graphics, step, 0, KEY, "W", mc.options.keyUp.isDown());
        key(graphics, 0, step, KEY, "A", mc.options.keyLeft.isDown());
        key(graphics, step, step, KEY, "S", mc.options.keyDown.isDown());
        key(graphics, step * 2, step, KEY, "D", mc.options.keyRight.isDown());

        int half = (WIDTH - GAP) / 2;
        key(graphics, 0, step * 2, half, Lang.tr("hud.lmb"), mc.mouseHandler.isLeftPressed());
        key(graphics, half + GAP, step * 2, half, Lang.tr("hud.rmb"), mc.mouseHandler.isRightPressed());

        key(graphics, 0, step * 3, WIDTH, Lang.tr("hud.space"), mc.options.keyJump.isDown());
    }
}
