package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** Ukrywa i blokuje kursor bez zamykania otwartego ekranu (Replay: obracanie kamery przy trzymanym lewym przycisku). */
public final class CursorLock {
    private CursorLock() {
    }

    public static double x(Minecraft mc) {
        return mc.mouseHandler.xpos();
    }

    public static double y(Minecraft mc) {
        return mc.mouseHandler.ypos();
    }

    public static void lock(Minecraft mc) {
        InputConstants.grabOrReleaseMouse(mc.getWindow(), 212995, x(mc), y(mc));
    }

    public static void unlock(Minecraft mc, double x, double y) {
        InputConstants.grabOrReleaseMouse(mc.getWindow(), 212993, x, y);
    }
}
