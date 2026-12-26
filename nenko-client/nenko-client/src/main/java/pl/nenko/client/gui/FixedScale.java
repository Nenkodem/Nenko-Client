package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Stala wielkosc interfejsu Nenko niezaleznie od "GUI Scale" w ustawieniach Minecrafta:
 * rysujemy w wirtualnym ukladzie, w ktorym jedna jednostka to zawsze TARGET pikseli ekranu.
 */
public final class FixedScale {
    public static final double TARGET = 2.0;

    /** Prawdziwa skala GUI w trakcie draw() (poza nim -1). */
    static double drawOrig = -1;

    private FixedScale() {
    }

    /** Mnoznik z wirtualnych jednostek na jednostki GUI Minecrafta. */
    public static float s() {
        return (float) (TARGET / Minecraft.getInstance().getWindow().getGuiScale());
    }

    /** Ile jednostek Nenko przypada na jedna jednostke vanillowego HUD (hotbar, serca) przy skali gracza. */
    public static float vanillaUnit() {
        double orig = drawOrig > 0 ? drawOrig
                : ScaleGuard.saved() > 0 ? ScaleGuard.saved() : Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (orig / TARGET);
    }

    public static int vw() {
        return Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScaledWidth() / s()));
    }

    public static int vh() {
        return Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScaledHeight() / s()));
    }

    /**
     * Rysuje elementy Nenko (HUD, powiadomienia) w stalej wielkosci: na czas rysowania skala GUI okna
     * jest ustawiona na TARGET, a rysunek skalowany tak, by wygladal tak samo przy kazdym "GUI Scale".
     */
    public static void draw(GuiGraphics g, Runnable r) {
        net.minecraft.client.Minecraft mc = Minecraft.getInstance();
        double orig = mc.getWindow().getGuiScale();
        if (Math.abs(orig - TARGET) < 1e-6) {
            r.run();
            return;
        }
        float s = (float) (TARGET / orig);
        drawOrig = orig;
        mc.getWindow().setGuiScale((int) TARGET);
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        try {
            r.run();
        } finally {
            g.pose().popMatrix();
            mc.getWindow().setGuiScale((int) orig);
            drawOrig = -1;
        }
    }
}
