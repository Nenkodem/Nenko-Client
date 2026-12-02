package pl.nenko.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Icons;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.Setting;

import java.util.List;

/**
 * Ustawienia jednej funkcji (otwierane kliknieciem w kafelek): wlaczenie, bindy i przelaczniki.
 * Klawisz zmieniasz klikajac w jego przycisk i naciskajac nowy klawisz (albo przycisk myszy).
 * Esc anuluje, Delete / Backspace usuwa bind.
 */
public class ModuleSettingsScreen extends Screen {
    private static final int ROW_H = 26;
    private static final int SWITCH_W = 36;
    private static final int SWITCH_H = 14;
    private static final int KEY_W = 96;
    private static final int KEY_H = 18;
    private static final int BACK_W = 80;
    private static final int BACK_H = 20;

    private final Module module;
    private KeySetting listening;

    public ModuleSettingsScreen(Module module) {
        super(Component.literal(module.getName()));
        this.module = module;
    }

    private List<Setting> settings() {
        return module.getSettings();
    }

    private int panelW() {
        return Math.min(280, this.width - 16);
    }

    private int panelH() {
        return 44 + (1 + settings().size()) * ROW_H + 36;
    }

    private int panelX() {
        return (this.width - panelW()) / 2;
    }

    private int panelY() {
        return Math.max(4, (this.height - panelH()) / 2);
    }

    private int rowY(int index) {
        return panelY() + 44 + index * ROW_H;
    }

    private int controlRight() {
        return panelX() + panelW() - 14;
    }

    private int backX() {
        return panelX() + (panelW() - BACK_W) / 2;
    }

    private int backY() {
        return panelY() + panelH() - BACK_H - 10;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        int px = panelX();
        int py = panelY();
        int pw = panelW();
        int ph = panelH();
        Ui.gradient(graphics, px, py, pw, ph, Theme.BG_TOP, Theme.BG_BOTTOM);
        Ui.outline(graphics, px, py, pw, ph, Theme.ACCENT_DARK);

        // naglowek: ikona + nazwa
        Icons.draw(graphics, module.getId(), px + 14, py + 14, 2, Theme.ACCENT);
        Ui.text(graphics, module.getName(), px + 40, py + 15, 1.5f, Theme.TEXT);

        // wiersz 0: wlaczenie funkcji
        drawRowLabel(graphics, "Enabled", 0);
        drawSwitch(graphics, controlRight() - SWITCH_W, rowY(0) + 6, module.isEnabled());

        // pozostale ustawienia
        for (int i = 0; i < settings().size(); i++) {
            Setting setting = settings().get(i);
            int row = i + 1;
            drawRowLabel(graphics, setting.getLabel(), row);
            if (setting instanceof BoolSetting bool) {
                drawSwitch(graphics, controlRight() - SWITCH_W, rowY(row) + 6, bool.get());
            } else if (setting instanceof KeySetting key) {
                int bx = controlRight() - KEY_W;
                int by = rowY(row) + 4;
                boolean hovered = Ui.inRect(mouseX, mouseY, bx, by, KEY_W, KEY_H);
                String label = key == listening ? "Press a key..." : key.getKeyName();
                Ui.button(graphics, bx, by, KEY_W, KEY_H, label, hovered || key == listening);
            }
        }

        Ui.button(graphics, backX(), backY(), BACK_W, BACK_H, "Back",
                Ui.inRect(mouseX, mouseY, backX(), backY(), BACK_W, BACK_H));
    }

    private void drawRowLabel(GuiGraphics graphics, String label, int row) {
        int y = rowY(row);
        graphics.fill(panelX() + 8, y + ROW_H - 2, panelX() + panelW() - 8, y + ROW_H - 1, 0x22FFFFFF);
        graphics.drawString(this.font, label, panelX() + 14, y + 9, Theme.TEXT);
    }

    private void drawSwitch(GuiGraphics graphics, int x, int y, boolean on) {
        graphics.fill(x, y, x + SWITCH_W, y + SWITCH_H, on ? Theme.ACCENT : Theme.OFF);
        int knobX = on ? x + SWITCH_W - SWITCH_H + 2 : x + 2;
        graphics.fill(knobX, y + 2, knobX + SWITCH_H - 4, y + SWITCH_H - 2, Theme.TEXT);
    }

    private void bind(KeySetting setting, InputConstants.Key key) {
        KeyMapping mapping = setting.getKey();
        mapping.setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        // podczas ustawiania bindu kazdy klik myszy staje sie nowym klawiszem
        if (listening != null) {
            bind(listening, InputConstants.Type.MOUSE.getOrCreate(event.button()));
            listening = null;
            return true;
        }

        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();

            if (Ui.inRect(mx, my, backX(), backY(), BACK_W, BACK_H)) {
                Minecraft.getInstance().setScreen(new ClickGuiScreen());
                return true;
            }

            // wiersz 0: wlaczenie funkcji (caly wiersz jest klikalny)
            if (Ui.inRect(mx, my, panelX() + 8, rowY(0), panelW() - 16, ROW_H)) {
                module.toggle();
                NenkoConfig.save(NenkoClient.MODULES);
                return true;
            }

            for (int i = 0; i < settings().size(); i++) {
                Setting setting = settings().get(i);
                int y = rowY(i + 1);
                if (setting instanceof BoolSetting bool) {
                    if (Ui.inRect(mx, my, panelX() + 8, y, panelW() - 16, ROW_H)) {
                        bool.toggle();
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                } else if (setting instanceof KeySetting key) {
                    if (Ui.inRect(mx, my, controlRight() - KEY_W, y + 4, KEY_W, KEY_H)) {
                        listening = key;
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (listening != null) {
            int code = event.key();
            if (code == GLFW.GLFW_KEY_ESCAPE) {
                // anuluj, bez zmiany bindu
            } else if (code == GLFW.GLFW_KEY_DELETE || code == GLFW.GLFW_KEY_BACKSPACE) {
                bind(listening, InputConstants.UNKNOWN);
            } else {
                bind(listening, InputConstants.Type.KEYSYM.getOrCreate(code));
            }
            listening = null;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
