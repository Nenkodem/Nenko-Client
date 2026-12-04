package pl.nenko.client.module;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Element HUD, ktory mozna wlaczyc/wylaczyc, przeciagnac w dowolne miejsce ekranu
 * i przeskalowac niezaleznie od innych elementow.
 * Rozmiary (getWidth/getHeight) i rysowanie sa w jednostkach "bez skali" -
 * skala elementu jest nakladana automatycznie.
 */
public abstract class HudWidget extends Module {
    public static final float MIN_SCALE = 0.5f;
    public static final float MAX_SCALE = 4.0f;

    /** Palety do ustawien wygladu (tlo ma przezroczystosc, tekst jest pelny). */
    private static final int[] BG_PRESETS = {0xAA0B0F0D, 0xCC000000, 0x80000000, 0xAA1E6B40, 0xAA1F3A5F,
            0xAA5F1F1F, 0xAA4A4A4A, 0x66FFFFFF};
    private static final int[] TEXT_PRESETS = {0xFFFFFFFF, 0xFFC8C8C8, 0xFF2ECC71, 0xFF55FFFF, 0xFF5599FF,
            0xFFFF77FF, 0xFFFF5555, 0xFFFFC832};

    private int x;
    private int y;
    private float scale;
    private BoolSetting backgroundEnabled;
    private ColorSetting backgroundColor;
    private ColorSetting textColor;

    protected HudWidget(String id, String name, boolean enabledByDefault, int x, int y, float scale) {
        super(id, name, enabledByDefault);
        this.x = x;
        this.y = y;
        this.scale = scale;
    }

    /** Dodaje ustawienia wygladu: tlo (wl./wyl.), kolor tla i kolor napisu. */
    protected void addStyleSettings() {
        backgroundEnabled = addSetting(new BoolSetting("bg", "Background", true));
        backgroundColor = addSetting(new ColorSetting("bgcolor", "Background color", BG_PRESETS[0], BG_PRESETS));
        textColor = addSetting(new ColorSetting("textcolor", "Text color", TEXT_PRESETS[0], TEXT_PRESETS));
    }

    /** Czy rysowac tlo (gdy element nie ma ustawien wygladu - tak). */
    public boolean isBackgroundShown() {
        return backgroundEnabled == null || backgroundEnabled.get();
    }

    /** Kolor tla ARGB (z przezroczystoscia). */
    public int getBackgroundColor() {
        return backgroundColor == null ? BG_PRESETS[0] : backgroundColor.get();
    }

    /** Kolor napisow ARGB. */
    public int getStyledTextColor() {
        return textColor == null ? TEXT_PRESETS[0] : textColor.get();
    }

    /** Szerokosc elementu bez skali. */
    public abstract int getWidth();

    /** Wysokosc elementu bez skali. */
    public abstract int getHeight();

    /** Rysuje zawartosc w lokalnych wspolrzednych (0,0 = lewy gorny rog elementu). */
    protected abstract void drawContent(GuiGraphics graphics);

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public float getScale() {
        return scale;
    }

    /** Ustawia skale (krok 0.05, zakres 0.5 - 4.0). */
    public void setScale(float value) {
        this.scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round(value * 20f) / 20f));
    }

    public int scaledWidth() {
        return Math.round(getWidth() * scale);
    }

    public int scaledHeight() {
        return Math.round(getHeight() * scale);
    }

    /** Pilnuje, zeby element nie wyszedl poza ekran. */
    public void clamp(int screenWidth, int screenHeight) {
        x = Math.max(0, Math.min(x, screenWidth - scaledWidth()));
        y = Math.max(0, Math.min(y, screenHeight - scaledHeight()));
    }

    /** Czy element ma byc rysowany na HUD w grze (edytor rysuje zawsze). */
    public boolean shouldRender() {
        return true;
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + scaledWidth()
                && mouseY >= y && mouseY < y + scaledHeight();
    }

    /** Rysuje element w jego pozycji, z uwzglednieniem jego skali. */
    public void draw(GuiGraphics graphics) {
        clamp(graphics.guiWidth(), graphics.guiHeight());
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        drawContent(graphics);
        graphics.pose().popMatrix();
    }
}
