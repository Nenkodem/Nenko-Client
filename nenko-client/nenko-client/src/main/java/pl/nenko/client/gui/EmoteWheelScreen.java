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
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Theme;

/** Kolo emotek: trzymasz klawisz, wskazujesz myszka i puszczasz (albo klikasz). Srodek i Esc anuluja. */
public class EmoteWheelScreen extends Screen {
    private static final int SLOTS = 8;
    private static final int W = 54;
    private static final int H = 58;
    /** Chwila emotki pokazywana jako nieruchoma klatka (kolejnosc jak w Emotes.Emote). */
    private static final float[] FRAMES = {0.17f, 0.26f, 0.85f, 0.55f, 0.39f, 1f, 0.17f, 0.5f};

    private int hovered = -1;
    private long hoveredAt;

    public EmoteWheelScreen() {
        super(Component.literal("Emotes"));
    }

    private int slotX(int i) {
        return this.width / 2 + (int) Math.round(Math.sin(i * Math.PI / 4) * 112) - W / 2;
    }

    private int slotY(int i) {
        return this.height / 2 - (int) Math.round(Math.cos(i * Math.PI / 4) * Math.min(90, this.height / 2 - H / 2 - 2)) - H / 2;
    }

    /** Slot wskazywany kierunkiem od srodka (0 = gora, dalej zgodnie z zegarem); -1 = nic. */
    private int slotAt(double mouseX, double mouseY) {
        double dx = mouseX - this.width / 2.0;
        double dy = mouseY - this.height / 2.0;
        if (dx * dx + dy * dy < 30 * 30) {
            return -1;
        }
        int i = Math.floorMod((int) Math.round(Math.atan2(dx, -dy) / (Math.PI / 4)), SLOTS);
        return i < Emotes.Emote.values().length ? i : -1;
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
            Emotes.play(Emotes.Emote.values()[slot]);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        int now = slotAt(mouseX, mouseY);
        if (now != hovered) {
            hovered = now;
            hoveredAt = System.nanoTime();
        }
        for (int i = 0; i < SLOTS; i++) {
            int x = slotX(i);
            int y = slotY(i);
            Ui.nenkoButton(graphics, x, y, W, H, "", i == hovered, false);
            if (i < Emotes.Emote.values().length) {
                Emotes.Emote emote = Emotes.Emote.values()[i];
                float time = i == hovered
                        ? ((System.nanoTime() - hoveredAt) / 1.0e9f) % emote.seconds
                        : FRAMES[i];
                graphics.enableScissor(x + 1, y + 1, x + W - 1, y + H - 1);
                EmotePreview.draw(graphics, emote, time, x + W / 2f, y + H - 6, 17f);
                graphics.disableScissor();
            }
        }
        String title = Lang.t("Emotes");
        NenkoFont.draw(graphics, this.font, title, (this.width - NenkoFont.width(this.font, title)) / 2,
                this.height / 2 - 4, Theme.MUTED);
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
