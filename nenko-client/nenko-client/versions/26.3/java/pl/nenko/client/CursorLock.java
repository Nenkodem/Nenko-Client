package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** 26.3: osobne metody blokowania kursora. */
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
        InputConstants.grabMouse(mc.getWindow(), x(mc), y(mc));
    }

    public static void unlock(Minecraft mc, double x, double y) {
        InputConstants.releaseMouse(mc.getWindow(), x, y);
    }
}
