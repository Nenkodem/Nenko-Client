package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Theme;
import pl.nenko.client.gui.Ui;
import pl.nenko.client.module.HudWidget;

import java.util.function.Supplier;

/** Element HUD z jedna linijka tekstu (np. "144 FPS", "32 ms"), bez ikony. */
public class TextWidget extends HudWidget {
    private static final int HEIGHT = 18;
    private static final int PADDING = 5;
    private static final int MIN_WIDTH = 40;

    private final Supplier<String> text;
    private String cached = "";
    private long cachedAt;

    public TextWidget(String id, String name, boolean enabledByDefault,
                      int x, int y, Supplier<String> text) {
        super(id, name, enabledByDefault, x, y, 1.0f);
        this.text = text;
        addStyleSettings();
    }

    @Override
    public int getWidth() {
        return Math.max(MIN_WIDTH, PADDING * 2 + mc.font.width(value()));
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    /** Tekst odswiezany co 200 ms (zamiast formatowania napisu w kazdej klatce). */
    private String value() {
        long now = System.currentTimeMillis();
        if (now - cachedAt > 200) {
            cachedAt = now;
            cached = text.get();
        }
        return cached;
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
        if (isBackgroundShown()) {
            Ui.draw9Tinted(graphics, Ui.HUD_TINT, 0, 0, getWidth(), HEIGHT, getBackgroundColor());
        }
        String value = value();
        // sam tekst (np. "144 FPS"), wysrodkowany w okienku
        graphics.drawString(mc.font, value, (getWidth() - mc.font.width(value)) / 2, (HEIGHT - 8) / 2, getTextColor());
    }
}
