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

    private int x;
    private int y;
    private float scale;

    protected HudWidget(String id, String name, boolean enabledByDefault, int x, int y, float scale) {
        super(id, name, enabledByDefault);
        this.x = x;
        this.y = y;
        this.scale = scale;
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
