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

import java.util.List;

/** Kolo emotek: trzymasz klawisz, wskazujesz myszka i puszczasz (albo klikasz). Srodek i Esc anuluja. */
public class EmoteWheelScreen extends Screen {
    private static final int SLOTS = 8;
    private static final int SIZE = 136;
    private static final int RADIUS = 196;

    private final List<Emotes.Emote> emotes = Emotes.equipped();
    private int hovered = -1;
    private long hoveredAt;

    public EmoteWheelScreen() {
        super(Component.literal("Emotes"));
    }

    /** Kolo wypelnia ekran niezaleznie od GUI Scale (projekt na 540 jednostek). */
    private float unit() {
        return Math.min(this.width, this.height) / 540f;
    }

    private int size() {
        return Math.round(SIZE * unit());
    }

    private int slotX(int i) {
        return this.width / 2 + Math.round((float) Math.sin(i * Math.PI / 4) * RADIUS * unit()) - size() / 2;
    }

    private int slotY(int i) {
        return this.height / 2 - Math.round((float) Math.cos(i * Math.PI / 4) * RADIUS * unit()) - size() / 2;
    }

    /** Slot wskazywany kierunkiem od srodka (0 = gora, dalej zgodnie z zegarem); -1 = nic. */
    private int slotAt(double mouseX, double mouseY) {
        double dx = mouseX - this.width / 2.0;
        double dy = mouseY - this.height / 2.0;
        double dead = 60 * unit();
        if (dx * dx + dy * dy < dead * dead) {
            return -1;
        }
        int i = Math.floorMod((int) Math.round(Math.atan2(dx, -dy) / (Math.PI / 4)), SLOTS);
        return i < emotes.size() ? i : -1;
    }

    private static boolean keyHeld() {
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(NenkoClient.EMOTE_KEY);
        long handle = Compat.windowHandle(Minecraft.getInstance().getWindow());
        if (key.getValue() < 0) {
            return false;
        }
        return key.getType() == InputConstants.Type.MOUSE
                ? GLFW.glfwGetMouseButton(handle, key.getValue()) == GLFW.GLFW_PRESS
                : GLFW.glfwGetKey(handle, key.getValue()) == GLFW.GLFW_PRESS;
    }

    private void choose(int slot) {
        Minecraft.getInstance().setScreen(null);
        if (slot >= 0) {
            Emotes.play(emotes.get(slot));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int now = slotAt(mouseX, mouseY);
        if (now != hovered) {
            hovered = now;
            hoveredAt = System.nanoTime();
        }
        int size = size();
        for (int i = 0; i < SLOTS; i++) {
            int x = slotX(i);
            int y = slotY(i);
            Ui.nenkoButton(graphics, x, y, size, size, "", i == hovered, false);
            if (i < emotes.size()) {
                Emotes.Emote emote = emotes.get(i);
                float time = i == hovered
                        ? ((System.nanoTime() - hoveredAt) / 1.0e9f) % emote.seconds
                        : EmotePreview.still(emote);
                EmotePreview.draw(graphics, emote, time, x + size / 2f, y + size * 0.94f, EmotePreview.fit(size, size));
            }
        }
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
