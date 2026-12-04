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
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ColorSetting;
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
    private static final int PANEL_H = 240;
    private static final int ROW_H = 26;
    private static final int SWITCH_W = 36;
    private static final int SWITCH_H = 14;
    private static final int KEY_W = 96;
    private static final int KEY_H = 18;
    private static final int SWATCH = 12;
    private static final int SWATCH_GAP = 3;
    private static final int BACK_W = 80;
    private static final int BACK_H = 20;

    private final Module module;
    private KeySetting listening;
    private int scroll;

    public ModuleSettingsScreen(Module module) {
        super(Component.literal(module.getName()));
        this.module = module;
    }

    private List<Setting> settings() {
        return module.getSettings();
    }

    private int panelW() {
        return Math.min(340, this.width - 16);
    }

    /** Wysokosc wszystkich wierszy ustawien. */
    private int contentH() {
        return (1 + settings().size()) * ROW_H;
    }

    /** Stala wysokosc okna (miesci ok. 6 wierszy); gdy ustawien jest wiecej, lista sie przewija. */
    private int panelH() {
        return Math.min(PANEL_H, this.height - 12);
    }

    private int viewTop() {
        return panelY() + 44;
    }

    private int viewBottom() {
        return panelY() + panelH() - 36;
    }

    private int maxScroll() {
        return Math.max(0, contentH() - (viewBottom() - viewTop()));
    }

    private int panelX() {
        return (this.width - panelW()) / 2;
    }

    private int panelY() {
        return Math.max(4, (this.height - panelH()) / 2);
    }

    private int rowY(int index) {
        return viewTop() + index * ROW_H - scroll;
    }

    private int controlRight() {
        return panelX() + panelW() - 14;
    }

    /** Lewy brzeg palety kolorow w wierszu (paleta jest przyklejona do prawej strony). */
    private int swatchStartX(ColorSetting color) {
        int n = color.getPresets().length;
        return controlRight() - (n * (SWATCH + SWATCH_GAP) - SWATCH_GAP);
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
        Ui.draw9(graphics, Ui.PANEL, px, py, pw, ph);
        Ui.draw9(graphics, Ui.PANEL_O, px, py, pw, ph);

        // naglowek: ikona + nazwa
        Icons.draw(graphics, module.getId(), px + 14, py + 12, 22, Theme.ACCENT);
        Ui.text(graphics, module.getName(), px + 42, py + 13, 2.0f, Theme.TEXT);

        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        graphics.enableScissor(px, viewTop(), px + pw, viewBottom());

        // wiersz 0: wlaczenie funkcji
        drawRowLabel(graphics, Lang.tr("ui.enabled"), 0);
        drawSwitch(graphics, controlRight() - SWITCH_W, rowY(0) + 6, module.isEnabled());

        // pozostale ustawienia
        for (int i = 0; i < settings().size(); i++) {
            Setting setting = settings().get(i);
            int row = i + 1;
            drawRowLabel(graphics, setting.getLabel(), row);
            if (setting instanceof BoolSetting bool) {
                drawSwitch(graphics, controlRight() - SWITCH_W, rowY(row) + 6, bool.get());
            } else if (setting instanceof ColorSetting color) {
                int[] presets = color.getPresets();
                int sy = rowY(row) + (ROW_H - SWATCH) / 2 - 1;
                for (int p = 0; p < presets.length; p++) {
                    int sx = swatchStartX(color) + p * (SWATCH + SWATCH_GAP);
                    // ciemne podloze, zeby bylo widac przezroczystosc tla
                    Ui.draw9Tinted(graphics, Ui.KNOB, sx, sy, SWATCH, SWATCH, 0xFF3A3A3A);
                    Ui.draw9Tinted(graphics, Ui.KNOB, sx, sy, SWATCH, SWATCH, presets[p]);
                    if (presets[p] == color.get()) {
                        Ui.outline(graphics, sx - 2, sy - 2, SWATCH + 4, SWATCH + 4, Theme.ACCENT);
                    }
                }
            } else if (setting instanceof KeySetting key) {
                int bx = controlRight() - KEY_W;
                int by = rowY(row) + 4;
                boolean hovered = Ui.inRect(mouseX, mouseY, bx, by, KEY_W, KEY_H);
                String label = key == listening ? Lang.tr("ui.presskey") : key.getKeyName();
                Ui.button(graphics, bx, by, KEY_W, KEY_H, label, hovered || key == listening);
            }
        }

        graphics.disableScissor();

        // wskaznik przewijania
        if (maxScroll() > 0) {
            int trackH = viewBottom() - viewTop();
            int barH = Math.max(12, trackH * trackH / contentH());
            int barY = viewTop() + (trackH - barH) * scroll / maxScroll();
            Ui.draw9Tinted(graphics, Ui.KNOB, px + pw - 8, barY, 3, barH, 0x88FFFFFF);
        }

        Ui.button(graphics, backX(), backY(), BACK_W, BACK_H, Lang.tr("ui.back"),
                Ui.inRect(mouseX, mouseY, backX(), backY(), BACK_W, BACK_H));
    }

    private void drawRowLabel(GuiGraphics graphics, String label, int row) {
        int y = rowY(row);
        graphics.fill(panelX() + 8, y + ROW_H - 2, panelX() + panelW() - 8, y + ROW_H - 1, 0x22FFFFFF);
        graphics.drawString(this.font, label, panelX() + 14, y + 9, Theme.TEXT);
    }

    private void drawSwitch(GuiGraphics graphics, int x, int y, boolean on) {
        Ui.toggle(graphics, x, y, SWITCH_W, SWITCH_H, on);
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

            // wiersze ustawien reaguja tylko na klik wewnatrz widocznego obszaru
            if (my < viewTop() || my >= viewBottom()) {
                return super.mouseClicked(event, doubleClick);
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
                } else if (setting instanceof ColorSetting color) {
                    int[] presets = color.getPresets();
                    int sy = y + (ROW_H - SWATCH) / 2 - 1;
                    for (int p = 0; p < presets.length; p++) {
                        int sx = swatchStartX(color) + p * (SWATCH + SWATCH_GAP);
                        if (Ui.inRect(mx, my, sx - 1, sy - 1, SWATCH + 2, SWATCH + 2)) {
                            color.set(presets[p]);
                            NenkoConfig.save(NenkoClient.MODULES);
                            return true;
                        }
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (maxScroll() > 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY) * 16));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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
