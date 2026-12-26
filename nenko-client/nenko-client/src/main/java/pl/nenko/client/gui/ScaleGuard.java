package pl.nenko.client.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * Ekrany Nenko (pakiet gui) zawsze maja ta sama wielkosc: gdy jeden jest otwarty, skala GUI okna
 * jest ustawiona na FixedScale.TARGET, a po zamknieciu wraca ta z ustawien Minecrafta.
 */
public final class ScaleGuard {
    private static double saved = -1;

    private ScaleGuard() {
    }

    /** Skala gracza zapamietana na czas otwartego ekranu Nenko (-1 = nic nie zmieniono). */
    static double saved() {
        return saved;
    }

    private static boolean ours(Screen screen) {
        return screen != null && screen.getClass().getName().startsWith("pl.nenko.client.gui.");
    }

    /** Wolane po inicjalizacji kazdego ekranu. */
    public static void onInit(Minecraft mc, Screen screen) {
        if (!ours(screen)) {
            return;
        }
        ScreenEvents.remove(screen).register(s -> restore(mc));
        if (FixedScale.drawOrig > 0) {
            // ekran otwarty w trakcie rysowania HUD (skala tymczasowo = TARGET): zapamietaj prawdziwa, tick dopasuje rozmiar
            saved = FixedScale.drawOrig;
            return;
        }
        if (Math.abs(mc.getWindow().getGuiScale() - FixedScale.TARGET) < 1e-6) {
            return;
        }
        saved = mc.getWindow().getGuiScale();
        mc.getWindow().setGuiScale((int) FixedScale.TARGET);
        screen.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    /** Co tick: przywraca skale, gdy otwarty ekran nie jest nasz (np. wyjscie do gry). */
    public static void tick(Minecraft mc) {
        if (saved < 0) {
            return;
        }
        if (!ours(mc.screen)) {
            restore(mc);
        } else if (Math.abs(mc.getWindow().getGuiScale() - FixedScale.TARGET) > 1e-6) {
            // okno zmienilo rozmiar i vanilla przeliczyla skale: zapamietaj nowa i ustaw nasza
            saved = mc.getWindow().getGuiScale();
            mc.getWindow().setGuiScale((int) FixedScale.TARGET);
            mc.screen.resize(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
    }

    private static void restore(Minecraft mc) {
        if (saved < 0) {
            return;
        }
        double orig = saved;
        saved = -1;
        mc.getWindow().setGuiScale((int) orig);
    }
}
