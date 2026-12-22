package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/** 26.4: osobne metody blokowania kursora. */
public final class CursorLock {
    private CursorLock() {
    }

    public static void lock(Minecraft mc) {
        InputConstants.grabMouse(mc.getWindow(), mc.mouseHandler.xpos(), mc.mouseHandler.ypos());
    }

    public static void unlock(Minecraft mc, double x, double y) {
        InputConstants.releaseMouse(mc.getWindow(), x, y);
    }
}
