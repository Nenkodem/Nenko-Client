package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Icons;
import pl.nenko.client.Theme;
import pl.nenko.client.gui.Ui;
import pl.nenko.client.module.HudWidget;

import java.util.function.Supplier;

/** Element HUD z ikona i jedna linijka tekstu (np. FPS, ping). */
public class TextWidget extends HudWidget {
    private static final int HEIGHT = 18;
    private static final int PADDING = 5;
    private static final int MIN_WIDTH = 60;

    private final Supplier<String> text;

    public TextWidget(String id, String name, boolean enabledByDefault,
                      int x, int y, Supplier<String> text) {
        super(id, name, enabledByDefault, x, y, 1.0f);
        this.text = text;
        addStyleSettings();
    }

    @Override
    public int getWidth() {
        return Math.max(MIN_WIDTH, PADDING + Icons.SIZE + PADDING + mc.font.width(text.get()) + PADDING + 2);
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    /** Kolor ikony i paska z boku (podklasy moga go zmieniac, np. TNT timer). */
    protected int getColor() {
        return Theme.ACCENT;
    }

    /** Kolor tekstu. */
    protected int getTextColor() {
        return getStyledTextColor();
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        int color = getColor();
        if (isBackgroundShown()) {
            Ui.draw9Tinted(graphics, Ui.HUD_TINT, 0, 0, getWidth(), HEIGHT, getBackgroundColor());
        }
        Icons.draw(graphics, getId(), PADDING + 1, (HEIGHT - Icons.SIZE) / 2, Icons.SIZE, color);
        graphics.drawString(mc.font, text.get(), PADDING + 1 + Icons.SIZE + PADDING, (HEIGHT - 8) / 2, getTextColor());
    }
}
