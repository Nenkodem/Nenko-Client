package pl.nenko.client.gui;

import pl.nenko.client.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Theme;

/** Okno potwierdzenia (np. przed usunieciem nagrania): tytul, opis, przycisk potwierdzenia i "Cancel". */
public class ConfirmScreen extends Screen {
    private static final int W = 270;
    private static final int H = 104;

    private final Screen previous;
    private final String title;
    private final String message;
    private final String confirmLabel;
    private final Runnable onConfirm;
    private Runnable onCancel;
    private boolean done;

    public ConfirmScreen(Screen previous, String title, String message, String confirmLabel, Runnable onConfirm) {
        super(Component.literal(title));
        this.previous = previous;
        this.title = Lang.t(title);
        this.message = Lang.t(message);
        this.confirmLabel = Lang.t(confirmLabel);
        this.onConfirm = onConfirm;
    }

    /** Wywolywane po anulowaniu (przycisk Anuluj albo Esc). */
    public ConfirmScreen onCancel(Runnable r) {
        this.onCancel = r;
        return this;
    }

    private int x() {
        return (this.width - W) / 2;
    }

    private int y() {
        return (this.height - H) / 2;
    }

    private void confirm() {
        done = true;
        Minecraft.getInstance().setScreen(previous);
        onConfirm.run();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (previous != null) {
            previous.render(graphics, -1, -1, delta);
        }
        graphics.fill(0, 0, this.width, this.height, 0xAA000000);
        Ui.draw9(graphics, Ui.PANEL, x(), y(), W, H);
        Ui.draw9(graphics, Ui.PANEL_O, x(), y(), W, H);
        Ui.text(graphics, title, x() + 16, y() + 14, 1.3f, Theme.TEXT);
        NenkoFont.draw(graphics, this.font, message, x() + 16, y() + 36, Theme.MUTED);
        int bw = (W - 32 - 8) / 2;
        int by = y() + H - 32;
        Ui.dangerButton(graphics, x() + 16, by, bw, 20, confirmLabel, Ui.inRect(mouseX, mouseY, x() + 16, by, bw, 20));
        Ui.button(graphics, x() + 16 + bw + 8, by, bw, 20, Lang.t("Cancel"),
                Ui.inRect(mouseX, mouseY, x() + 16 + bw + 8, by, bw, 20));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int bw = (W - 32 - 8) / 2;
            int by = y() + H - 32;
            if (Ui.inRect(event.x(), event.y(), x() + 16, by, bw, 20)) {
                confirm();
                return true;
            }
            if (Ui.inRect(event.x(), event.y(), x() + 16 + bw + 8, by, bw, 20)) {
                onClose();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            confirm();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(previous);
        if (!done && onCancel != null) {
            onCancel.run();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
