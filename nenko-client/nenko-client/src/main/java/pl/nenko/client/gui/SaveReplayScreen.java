package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Lang;
import pl.nenko.client.Theme;
import pl.nenko.client.replay.ReplayRecorder;

/** Po zakonczeniu nagrania: nazwa klipu oraz zapisz / usun. Esc zapisuje pod proponowana nazwa. */
public class SaveReplayScreen extends Screen {
    private static final int W = 260;
    private static final int H = 112;

    private final ReplayRecorder.Pending pending;
    private final Screen previous;
    private EditBox nameBox;
    private long discardArmed;

    public SaveReplayScreen(ReplayRecorder.Pending pending, Screen previous) {
        super(Component.literal("Replay"));
        this.pending = pending;
        this.previous = previous;
    }

    private int x() {
        return (this.width - W) / 2;
    }

    private int y() {
        return (this.height - H) / 2;
    }

    @Override
    protected void init() {
        nameBox = new EditBox(this.font, x() + 16, y() + 44, W - 32, 20, Component.literal("Name"));
        nameBox.setMaxLength(48);
        nameBox.setValue(pending.name());
        this.addRenderableWidget(nameBox);
        this.setInitialFocus(nameBox);
    }

    private void finish(boolean save) {
        ReplayRecorder.resolvePending(pending, save, nameBox.getValue());
        Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        Ui.draw9(graphics, Ui.PANEL, x(), y(), W, H);
        Ui.draw9(graphics, Ui.PANEL_O, x(), y(), W, H);
        Ui.text(graphics, Lang.tr("replay.title", "Recording finished"), x() + 16, y() + 14, 1.3f, Theme.TEXT);
        long sec = Math.max(0, (pending.end() - pending.start()) / 1000);
        graphics.drawString(this.font, String.format("%d:%02d", sec / 60, sec % 60), x() + 16, y() + 30, Theme.MUTED);
        nameBox.render(graphics, mouseX, mouseY, delta);
        boolean armed = discardArmed != 0 && System.currentTimeMillis() - discardArmed < 3000;
        int by = y() + H - 32;
        int bw = (W - 32 - 8) / 2;
        Ui.button(graphics, x() + 16, by, bw, 20, Lang.tr("replay.save", "Save"), Ui.inRect(mouseX, mouseY, x() + 16, by, bw, 20));
        Ui.button(graphics, x() + 16 + bw + 8, by, bw, 20,
                armed ? Lang.tr("friends.sure", "Sure?") : Lang.tr("replay.discard", "Discard"),
                Ui.inRect(mouseX, mouseY, x() + 16 + bw + 8, by, bw, 20));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int by = y() + H - 32;
            int bw = (W - 32 - 8) / 2;
            if (Ui.inRect(event.x(), event.y(), x() + 16, by, bw, 20)) {
                finish(true);
                return true;
            }
            if (Ui.inRect(event.x(), event.y(), x() + 16 + bw + 8, by, bw, 20)) {
                if (discardArmed != 0 && System.currentTimeMillis() - discardArmed < 3000) {
                    finish(false);
                } else {
                    discardArmed = System.currentTimeMillis();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            finish(true);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        finish(true);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
