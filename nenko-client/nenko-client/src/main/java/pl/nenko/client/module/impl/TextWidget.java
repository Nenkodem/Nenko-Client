package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Theme;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.HudWidget;

import java.util.function.Supplier;

/** Element HUD z jedna linijka tekstu (np. "144 FPS", "32 ms"), bez ikony. */
public class TextWidget extends HudWidget {
    private static final int HEIGHT = 18;
    private static final int PADDING = 5;
    private static final int MIN_WIDTH = 40;

    private final Supplier<String> text;
    private final BoolSetting dynamic;
    private String template;
    private int maxWidth;
    private String cached = "";
    private long cachedAt;
    private int cachedWidth;

    public TextWidget(String id, String name, boolean enabledByDefault,
                      int x, int y, Supplier<String> text) {
        super(id, name, enabledByDefault, x, y, 1.0f);
        this.text = text;
        addStyleSettings();
        addBorderSettings();
        dynamic = addSetting(new BoolSetting("dynamic", "Dynamic width", false));
    }

    /** Najdluzszy typowy tekst: przy stalej szerokosci okienko ma co najmniej taka szerokosc. */
    public TextWidget withTemplate(String template) {
        this.template = template;
        return this;
    }

    @Override
    public int getWidth() {
        value();
        int w = PADDING * 2 + cachedWidth;
        if (dynamic.get()) {
            return Math.max(MIN_WIDTH, w);
        }
        if (template != null) {
            maxWidth = Math.max(maxWidth, PADDING * 2 + mc.font.width(template));
        }
        maxWidth = Math.max(maxWidth, w);
        return Math.max(MIN_WIDTH, maxWidth);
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
            cachedWidth = mc.font.width(cached);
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
        drawFrame(graphics, getWidth(), HEIGHT);
        String value = value();
        // sam tekst (np. "144 FPS"), wysrodkowany w okienku
        graphics.drawString(mc.font, value, (getWidth() - cachedWidth) / 2, (HEIGHT - 8) / 2, getTextColor());
    }
}
