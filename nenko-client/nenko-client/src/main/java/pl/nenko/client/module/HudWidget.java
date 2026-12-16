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

    private static final int[] BORDER_PRESETS = {0xFF2ECC71, 0xFFFFFFFF, 0xFFC8C8C8, 0xFF55FFFF, 0xFF5599FF,
            0xFFFF77FF, 0xFFFF5555, 0xFFFFC832};

    private int x;
    private int y;
    private float scale;
    private BoolSetting backgroundEnabled;
    private ColorSetting backgroundColor;
    private ColorSetting textColor;
    private BoolSetting borderEnabled;
    private ColorSetting borderColor;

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

    /** Dodaje opcje obramowki (dla elementow z tekstem): wl./wyl. i kolor. */
    protected void addBorderSettings() {
        borderEnabled = addSetting(new BoolSetting("border", "Border", false));
        borderColor = addSetting(new ColorSetting("bordercolor", "Border color", BORDER_PRESETS[0], BORDER_PRESETS));
        borderColor.setVisibleWhen(borderEnabled::get);
    }

    /** Rysuje tlo i/lub obramowke elementu o rozmiarze w x h. */
    protected void drawFrame(GuiGraphics graphics, int w, int h) {
        if (isBackgroundShown()) {
            pl.nenko.client.gui.Ui.draw9Tinted(graphics, pl.nenko.client.gui.Ui.HUD_TINT, 0, 0, w, h, getBackgroundColor());
        }
        if (borderEnabled != null && borderEnabled.get()) {
            pl.nenko.client.gui.Ui.draw9Tinted(graphics, pl.nenko.client.gui.Ui.HUD_BORDER, 0, 0, w, h, borderColor.get());
        }
    }

    /** Plynny kolor od zielonego (t = 0) przez zolty do czerwonego (t = 1). */
    protected static int gradient(float t) {
        t = Math.max(0f, Math.min(1f, t));
        int from = t < 0.5f ? 0x55FF55 : 0xFFFF55;
        int to = t < 0.5f ? 0xFFFF55 : 0xFF5555;
        float k = t < 0.5f ? t * 2f : (t - 0.5f) * 2f;
        int r = (int) (((from >> 16) & 255) + ((((to >> 16) & 255) - ((from >> 16) & 255)) * k));
        int g = (int) (((from >> 8) & 255) + ((((to >> 8) & 255) - ((from >> 8) & 255)) * k));
        int b = (int) ((from & 255) + (((to & 255) - (from & 255)) * k));
        return 0xFF000000 | (r << 16) | (g << 8) | b;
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

    /** Rozmiar ekranu z ostatniego rysowania (do pozycjonowania bez zapamietywania przesuniecia). */
    private int screenW = 100000;
    private int screenH = 100000;

    /** Zapisana pozycja (to ona trafia do configu; nie zmienia sie przy zmianie rozmiaru okna). */
    public int getRawX() {
        return x;
    }

    public int getRawY() {
        return y;
    }

    protected int clampX(int value) {
        return Math.max(0, Math.min(value, screenW - scaledWidth()));
    }

    protected int clampY(int value) {
        return Math.max(0, Math.min(value, screenH - scaledHeight()));
    }

    protected int screenWidth() {
        return screenW;
    }

    protected int screenHeight() {
        return screenH;
    }

    /** Pozycja, w ktorej element jest teraz widoczny (zapisana pozycja przycieta do ekranu). */
    public int getX() {
        return clampX(x);
    }

    public int getY() {
        return clampY(y);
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

    /** Zapamietuje rozmiar ekranu; zapisana pozycja zostaje (element tylko wyswietla sie w granicach ekranu). */
    public void clamp(int screenWidth, int screenHeight) {
        screenW = screenWidth;
        screenH = screenHeight;
    }

    /** Czy element ma byc rysowany na HUD w grze (edytor rysuje zawsze). */
    public boolean shouldRender() {
        return true;
    }

    public boolean contains(double mouseX, double mouseY) {
        int cx = getX();
        int cy = getY();
        return mouseX >= cx && mouseX < cx + scaledWidth()
                && mouseY >= cy && mouseY < cy + scaledHeight();
    }

    /** Rysuje element w jego pozycji, z uwzglednieniem jego skali. */
    public void draw(GuiGraphics graphics) {
        clamp(graphics.guiWidth(), graphics.guiHeight());
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) getX(), (float) getY());
        graphics.pose().scale(scale, scale);
        drawContent(graphics);
        graphics.pose().popMatrix();
    }
}
