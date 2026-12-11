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
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;

/**
 * Ogolne ustawienia klienta (zebatka w menu): jezyk (automatycznie wg Minecrafta albo wybrany recznie),
 * klawisz otwierajacy menu i animacja menu. Klawisz zmieniasz klikajac w niego i naciskajac nowy
 * (albo przycisk myszy); Esc anuluje.
 */
public class ClientSettingsScreen extends Screen {
    private static final int PANEL_W = 364;
    private static final int PANEL_H = 250;
    private static final int ROW_H = 24;
    private static final int BTN_W = 130;
    private static final int BTN_H = 18;
    private static final int SWITCH_W = 36;
    private static final int SWITCH_H = 14;
    private static final int BACK_W = 80;
    private static final int BACK_H = 20;

    /** Nazwy jezykow w ich wlasnych jezykach, w kolejnosci Lang.Language. */
    private static final String[] NAMES = {"English", "Polski", "Español", "Русский", "Deutsch", "Français",
            "Italiano", "中文", "हिन्दी", "العربية", "বাংলা", "Português", "Bahasa Indonesia", "日本語", "Türkçe",
            "Українська", "Română"};

    private static final int MIC_W = 200;

    /** 0 = nic, 1 = klawisz menu, 2 = klawisz znajomych, 3 = klawisz push-to-talk. */
    private int listening;
    private boolean micOpen;
    private java.util.List<String> micList = java.util.List.of();

    private static final int MIC_ITEM_H = 15;
    private static final int MIC_MAX = 10;

    public ClientSettingsScreen() {
        super(Component.literal("Nenko Client"));
    }

    private int panelX() {
        return (this.width - PANEL_W) / 2;
    }

    private int panelY() {
        return Math.max(4, (this.height - PANEL_H) / 2);
    }

    private int controlRight() {
        return panelX() + PANEL_W - 14;
    }

    private int rowY(int index) {
        return panelY() + 44 + index * ROW_H;
    }

    private int backX() {
        return panelX() + (PANEL_W - BACK_W) / 2;
    }

    private int backY() {
        return panelY() + PANEL_H - BACK_H - 10;
    }

    private static String languageLabel() {
        Lang.Language chosen = Lang.getOverride();
        return chosen == null ? "Auto (" + NAMES[Lang.current().ordinal()] + ")" : NAMES[chosen.ordinal()];
    }

    /** Przelacza jezyk: Auto -> English -> Polski -> ... -> Auto (w lewo odwrotnie). */
    private static void cycleLanguage(int direction) {
        Lang.Language[] all = Lang.Language.values();
        int index = Lang.getOverride() == null ? -1 : Lang.getOverride().ordinal();
        index += direction;
        if (index >= all.length) {
            index = -1;
        } else if (index < -1) {
            index = all.length - 1;
        }
        Lang.setOverride(index < 0 ? null : all[index]);
        NenkoConfig.save(NenkoClient.MODULES);
    }

    private void drawRowLabel(GuiGraphics graphics, String label, int row) {
        int y = rowY(row);
        graphics.fill(panelX() + 8, y + ROW_H - 2, panelX() + PANEL_W - 8, y + ROW_H - 1, 0x22FFFFFF);
        graphics.drawString(this.font, label, panelX() + 14, y + 9, Theme.TEXT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        int px = panelX();
        int py = panelY();
        Ui.draw9(graphics, Ui.PANEL, px, py, PANEL_W, PANEL_H);
        Ui.draw9(graphics, Ui.PANEL_O, px, py, PANEL_W, PANEL_H);

        Icons.draw(graphics, "settings", px + 14, py + 12, 22, Theme.ACCENT);
        Ui.text(graphics, "Settings", px + 42, py + 13, 2.0f, Theme.TEXT);

        // jezyk
        drawRowLabel(graphics, "Language", 0);
        int bx = controlRight() - BTN_W;
        Ui.button(graphics, bx, rowY(0) + 4, BTN_W, BTN_H, languageLabel(),
                Ui.inRect(mouseX, mouseY, bx, rowY(0) + 4, BTN_W, BTN_H));

        // klawisz menu
        drawRowLabel(graphics, "Menu key", 1);
        KeyMapping key = NenkoClient.OPEN_GUI_KEY;
        String keyLabel = listening == 1 ? Lang.tr("ui.presskey") : key.getTranslatedKeyMessage().getString();
        Ui.button(graphics, bx, rowY(1) + 4, BTN_W, BTN_H, keyLabel,
                listening == 1 || Ui.inRect(mouseX, mouseY, bx, rowY(1) + 4, BTN_W, BTN_H));

        // klawisz menu znajomych
        drawRowLabel(graphics, "Friends key", 2);
        String friendsLabel = listening == 2 ? Lang.tr("ui.presskey")
                : NenkoClient.FRIENDS_KEY.getTranslatedKeyMessage().getString();
        Ui.button(graphics, bx, rowY(2) + 4, BTN_W, BTN_H, friendsLabel,
                listening == 2 || Ui.inRect(mouseX, mouseY, bx, rowY(2) + 4, BTN_W, BTN_H));

        // animacja menu
        drawRowLabel(graphics, "Menu animation", 3);
        Ui.toggle(graphics, controlRight() - SWITCH_W, rowY(3) + 6, SWITCH_W, SWITCH_H, ClientSettings.menuAnimations);

        // mikrofon do rozmow
        drawRowLabel(graphics, "Call microphone", 4);
        int mx0 = controlRight() - MIC_W;
        Ui.button(graphics, mx0, rowY(4) + 4, MIC_W, BTN_H, this.font.plainSubstrByWidth(ClientSettings.micLabel(), MIC_W - 10),
                Ui.inRect(mouseX, mouseY, mx0, rowY(4) + 4, MIC_W, BTN_H));

        // push-to-talk
        drawRowLabel(graphics, "Push to talk (calls)", 5);
        Ui.toggle(graphics, controlRight() - SWITCH_W, rowY(5) + 5, SWITCH_W, SWITCH_H, ClientSettings.pushToTalk);
        drawRowLabel(graphics, "Push-to-talk key", 6);
        String pttLabel = listening == 3 ? Lang.tr("ui.presskey")
                : NenkoClient.CALL_PTT_KEY.getTranslatedKeyMessage().getString();
        Ui.button(graphics, bx, rowY(6) + 3, BTN_W, BTN_H, pttLabel,
                listening == 3 || Ui.inRect(mouseX, mouseY, bx, rowY(6) + 3, BTN_W, BTN_H));

        Ui.button(graphics, backX(), backY(), BACK_W, BACK_H, Lang.tr("ui.back"),
                Ui.inRect(mouseX, mouseY, backX(), backY(), BACK_W, BACK_H));

        if (micOpen) {
            int n = Math.min(MIC_MAX, micList.size());
            int lx = micListX();
            int ly = micListY(n);
            int lw = MIC_W;
            Ui.draw9(graphics, Ui.PANEL, lx, ly, lw, n * MIC_ITEM_H + 4);
            Ui.draw9(graphics, Ui.PANEL_O, lx, ly, lw, n * MIC_ITEM_H + 4);
            for (int i = 0; i < n; i++) {
                String choice = micList.get(i);
                int iy = ly + 2 + i * MIC_ITEM_H;
                boolean hover = Ui.inRect(mouseX, mouseY, lx + 2, iy, lw - 4, MIC_ITEM_H);
                if (hover) {
                    graphics.fill(lx + 2, iy, lx + lw - 2, iy + MIC_ITEM_H, 0x33FFFFFF);
                }
                int color = choice.equals(ClientSettings.micDevice) ? Theme.ACCENT : Theme.TEXT;
                graphics.drawString(this.font, this.font.plainSubstrByWidth(ClientSettings.micLabel(choice), lw - 14),
                        lx + 6, iy + 4, color);
            }
        }
    }

    private int micListX() {
        return controlRight() - MIC_W;
    }

    private int micListY(int n) {
        return Math.max(2, rowY(4) + 4 - n * MIC_ITEM_H - 6);
    }

    private void bind(InputConstants.Key key) {
        KeyMapping mapping = listening == 2 ? NenkoClient.FRIENDS_KEY
                : listening == 3 ? NenkoClient.CALL_PTT_KEY : NenkoClient.OPEN_GUI_KEY;
        mapping.setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (listening != 0) {
            bind(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            listening = 0;
            return true;
        }
        double mx = event.x();
        double my = event.y();
        int bx = controlRight() - BTN_W;

        if (micOpen) {
            int n = Math.min(MIC_MAX, micList.size());
            if (event.button() == 0 && Ui.inRect(mx, my, micListX(), micListY(n), MIC_W, n * MIC_ITEM_H + 4)) {
                int i = (int) ((my - micListY(n) - 2) / MIC_ITEM_H);
                if (i >= 0 && i < n) {
                    ClientSettings.micDevice = micList.get(i);
                    NenkoConfig.save(NenkoClient.MODULES);
                }
            }
            micOpen = false;
            return true;
        }

        if (event.button() == 0 && Ui.inRect(mx, my, backX(), backY(), BACK_W, BACK_H)) {
            NenkoConfig.save(NenkoClient.MODULES);
            Minecraft.getInstance().setScreen(new ClickGuiScreen());
            return true;
        }
        // jezyk: lewy przycisk = dalej, prawy = wstecz
        if (Ui.inRect(mx, my, bx, rowY(0) + 4, BTN_W, BTN_H)) {
            cycleLanguage(event.button() == 1 ? -1 : 1);
            return true;
        }
        if (event.button() == 0 && Ui.inRect(mx, my, bx, rowY(1) + 4, BTN_W, BTN_H)) {
            listening = 1;
            return true;
        }
        if (event.button() == 0 && Ui.inRect(mx, my, bx, rowY(2) + 4, BTN_W, BTN_H)) {
            listening = 2;
            return true;
        }
        if (event.button() == 0 && Ui.inRect(mx, my, controlRight() - MIC_W, rowY(4) + 4, MIC_W, BTN_H)) {
            micList = ClientSettings.micChoices();
            micOpen = true;
            return true;
        }
        if (event.button() == 0 && Ui.inRect(mx, my, panelX() + 8, rowY(5), PANEL_W - 16, ROW_H)) {
            ClientSettings.pushToTalk = !ClientSettings.pushToTalk;
            NenkoConfig.save(NenkoClient.MODULES);
            return true;
        }
        if (event.button() == 0 && Ui.inRect(mx, my, bx, rowY(6) + 3, BTN_W, BTN_H)) {
            listening = 3;
            return true;
        }
        if (event.button() == 0 && Ui.inRect(mx, my, panelX() + 8, rowY(3), PANEL_W - 16, ROW_H)) {
            ClientSettings.menuAnimations = !ClientSettings.menuAnimations;
            NenkoConfig.save(NenkoClient.MODULES);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (micOpen && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            micOpen = false;
            return true;
        }
        if (listening != 0) {
            int code = event.key();
            // Esc, Delete i Backspace tylko anuluja - klawisz menu nie moze zostac nieprzypisany
            if (code != GLFW.GLFW_KEY_ESCAPE && code != GLFW.GLFW_KEY_DELETE && code != GLFW.GLFW_KEY_BACKSPACE) {
                bind(InputConstants.Type.KEYSYM.getOrCreate(code));
            }
            listening = 0;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
