package pl.nenko.client.module;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import pl.nenko.client.NenkoConfig;

/**
 * Element HUD, ktory mozna wlaczyc/wylaczyc i przeciagnac w dowolne miejsce ekranu.
 * Rozmiary (getWidth/getHeight) i rysowanie sa w jednostkach "bez skali" -
 * skala HUD ({@link NenkoConfig#scale}) jest nakladana automatycznie.
 */
public abstract class HudWidget extends Module {
    private int x;
    private int y;

    protected HudWidget(String id, String name, Item icon, boolean enabledByDefault, int x, int y) {
        super(id, name, icon, enabledByDefault);
        this.x = x;
        this.y = y;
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

    public int scaledWidth() {
        return Math.round(getWidth() * NenkoConfig.scale);
    }

    public int scaledHeight() {
        return Math.round(getHeight() * NenkoConfig.scale);
    }

    /** Pilnuje, zeby element nie wyszedl poza ekran. */
    public void clamp(int screenWidth, int screenHeight) {
        x = Math.max(0, Math.min(x, screenWidth - scaledWidth()));
        y = Math.max(0, Math.min(y, screenHeight - scaledHeight()));
    }

    public boolean contains(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + scaledWidth()
                && mouseY >= y && mouseY < y + scaledHeight();
    }

    /** Rysuje element w jego pozycji, z uwzglednieniem skali. */
    public void draw(GuiGraphics graphics) {
        clamp(graphics.guiWidth(), graphics.guiHeight());
        float scale = NenkoConfig.scale;
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        drawContent(graphics);
        graphics.pose().popMatrix();
    }
}
