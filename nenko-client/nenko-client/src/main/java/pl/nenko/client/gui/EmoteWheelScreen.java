package pl.nenko.client.gui;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Compat;
import pl.nenko.client.Emotes;
import pl.nenko.client.NenkoClient;

/** Kolo emotek: trzymasz klawisz, wskazujesz myszka i puszczasz (albo klikasz). Srodek i Esc anuluja. */
public class EmoteWheelScreen extends Screen {
    private int hovered = -1;
    private long hoveredAt;

    public EmoteWheelScreen() {
        super(Component.literal("Emotes"));
    }

    /** Kolo wypelnia ekran niezaleznie od GUI Scale. */
    private EmoteRing ring() {
        return new EmoteRing(this.width / 2, this.height / 2, Math.min(this.width, this.height));
    }

    private int slotAt(double mouseX, double mouseY) {
        int i = ring().directionAt(mouseX, mouseY);
        return i >= 0 && Emotes.inSlot(i) != null ? i : -1;
    }

    private static boolean keyHeld() {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(NenkoClient.EMOTE_KEY);
        long handle = Compat.windowHandle(Minecraft.getInstance().getWindow());
        if (key.getValue() < 0) {
            return false;
        }
        if (!pl.nenko.client.KeyCombos.held(NenkoClient.EMOTE_KEY)) {
            return false;
        }
        return key.getType() == InputConstants.Type.MOUSE
                ? GLFW.glfwGetMouseButton(handle, key.getValue()) == GLFW.GLFW_PRESS
                : GLFW.glfwGetKey(handle, key.getValue()) == GLFW.GLFW_PRESS;
    }

    private void choose(int slot) {
        Minecraft.getInstance().setScreen(null);
        if (slot >= 0) {
            Emotes.play(Emotes.inSlot(slot));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int now = slotAt(mouseX, mouseY);
        if (now != hovered) {
            hovered = now;
            hoveredAt = System.nanoTime();
        }
        ring().draw(graphics, hovered, hoveredAt);
        if (!keyHeld()) {
            choose(hovered);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // bez rozmycia: widac gre
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            choose(slotAt(event.x(), event.y()));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
