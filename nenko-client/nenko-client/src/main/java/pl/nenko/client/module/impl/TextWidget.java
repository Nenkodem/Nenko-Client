package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import pl.nenko.client.module.HudWidget;

import java.util.function.Supplier;

/** Prosty element HUD z jedna linijka tekstu (np. FPS, ping). */
public class TextWidget extends HudWidget {
    private static final int HEIGHT = 18;
    private static final int PADDING = 5;
    private static final int MIN_WIDTH = 56;

    private final Supplier<String> text;

    public TextWidget(String id, String name, Item icon, boolean enabledByDefault,
                      int x, int y, Supplier<String> text) {
        super(id, name, icon, enabledByDefault, x, y);
        this.text = text;
    }

    @Override
    public int getWidth() {
        return Math.max(MIN_WIDTH, mc.font.width(text.get()) + PADDING * 2 + 3);
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        int width = getWidth();
        graphics.fill(0, 0, width, HEIGHT, 0x99000000);
        graphics.fill(0, 0, 2, HEIGHT, 0xFFB26BFF);
        graphics.drawString(mc.font, text.get(), PADDING + 2, (HEIGHT - 8) / 2, 0xFFFFFFFF);
    }
}
