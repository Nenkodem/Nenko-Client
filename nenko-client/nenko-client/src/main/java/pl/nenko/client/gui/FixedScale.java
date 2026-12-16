package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;

/**
 * Stala wielkosc interfejsu Nenko niezaleznie od "GUI Scale" w ustawieniach Minecrafta:
 * rysujemy w wirtualnym ukladzie, w ktorym jedna jednostka to zawsze TARGET pikseli ekranu.
 */
public final class FixedScale {
    public static final double TARGET = 2.0;

    private FixedScale() {
    }

    /** Mnoznik z wirtualnych jednostek na jednostki GUI Minecrafta. */
    public static float s() {
        return (float) (TARGET / Minecraft.getInstance().getWindow().getGuiScale());
    }

    public static int vw() {
        return Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScaledWidth() / s()));
    }

    public static int vh() {
        return Math.max(1, Math.round(Minecraft.getInstance().getWindow().getGuiScaledHeight() / s()));
    }
}
