package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import pl.nenko.client.module.Module;

import java.util.ArrayDeque;
import java.util.Deque;

/** Znak wodny + FPS, CPS, koordynaty, ping. */
public class HudInfoModule extends Module {
    private final Deque<Long> clicks = new ArrayDeque<>();
    private boolean wasLeftDown;

    public HudInfoModule() {
        super("HUD", "FPS, CPS, koordy i ping na ekranie", true);
    }

    private int getCps() {
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000L) {
            clicks.pollFirst();
        }
        return clicks.size();
    }

    private int getPing() {
        ClientPacketListener connection = mc.getConnection();
        if (connection == null || mc.player == null) {
            return 0;
        }
        PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    @Override
    public void onHud(GuiGraphics graphics) {
        if (mc.player == null || mc.options.hideGui) {
            return;
        }

        // wykrywanie klikniec (co klatke, dokladniej niz co tick)
        boolean leftDown = mc.mouseHandler.isLeftPressed();
        if (leftDown && !wasLeftDown) {
            clicks.addLast(System.currentTimeMillis());
        }
        wasLeftDown = leftDown;

        int x = 4;
        int y = 4;
        int line = 11;

        graphics.drawString(mc.font, "Nenko Client", x, y, 0xFFB26BFF);
        y += line + 2;
        graphics.drawString(mc.font, "FPS: " + mc.getFps(), x, y, 0xFFFFFFFF);
        y += line;
        graphics.drawString(mc.font, "CPS: " + getCps(), x, y, 0xFFFFFFFF);
        y += line;
        graphics.drawString(mc.font, String.format("XYZ: %.1f / %.1f / %.1f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ()), x, y, 0xFFFFFFFF);
        y += line;
        graphics.drawString(mc.font, "Ping: " + getPing() + " ms", x, y, 0xFFFFFFFF);
    }
}
