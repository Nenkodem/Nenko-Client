package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** 26.4: pozycja kursora tylko jako skalowana, wiec przeliczamy ja z powrotem na piksele okna. */
public final class CursorLock {
    private CursorLock() {
    }

    public static double x(Minecraft mc) {
        return mc.mouseHandler.getScaledXPos(mc.getWindow()) * mc.getWindow().getGuiScale();
    }

    public static double y(Minecraft mc) {
        return mc.mouseHandler.getScaledYPos(mc.getWindow()) * mc.getWindow().getGuiScale();
    }

    public static void lock(Minecraft mc) {
        InputConstants.grabMouse(mc.getWindow(), x(mc), y(mc));
    }

    public static void unlock(Minecraft mc, double x, double y) {
        InputConstants.releaseMouse(mc.getWindow(), x, y);
    }
}
