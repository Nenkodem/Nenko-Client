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
    private static final int PANEL_H = 270;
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
    private boolean langOpen;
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
        return panelY() + 74 + index * ROW_H;
    }

    // kategorie: 0 = General, 1 = Voice chat
    private int tab;

    private static final int LANG = 0;
    private static final int MENU_KEY = 1;
    private static final int FRIENDS_KEY_ROW = 2;
    private static final int ANIM = 3;
    private static final int MIC = 10;
    private static final int PTT = 11;
    private static final int PTT_KEY = 12;
    private static final int DND = 13;

    /** Wiersze biezacej kategorii; klawisz push-to-talk pojawia sie tylko gdy push-to-talk jest wlaczony. */
    private java.util.List<Integer> rows() {
        java.util.List<Integer> r = new java.util.ArrayList<>();
        if (tab == 0) {
            r.add(LANG);
            r.add(MENU_KEY);
            r.add(FRIENDS_KEY_ROW);
            r.add(ANIM);
        } else {
            r.add(MIC);
            r.add(PTT);
            if (ClientSettings.pushToTalk) {
                r.add(PTT_KEY);
            }
            r.add(DND);
        }
        return r;
    }

    private int rowOf(int id) {
        return rows().indexOf(id);
    }

    private int tabX(int i) {
        return panelX() + 14 + i * 104;
    }

    private int tabY() {
        return panelY() + 44;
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
        Lang.Language[] all = Lang.ENABLED.toArray(new Lang.Language[0]);
        int index = Lang.getOverride() == null ? -1 : Lang.ENABLED.indexOf(Lang.getOverride());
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
        Ui.text(graphics, Lang.t("Settings"), px + 42, py + 13, 2.0f, Theme.TEXT);

        for (int i = 0; i < 2; i++) {
            boolean on = tab == i;
            Ui.button(graphics, tabX(i), tabY(), 100, 20, i == 0 ? Lang.t("General") : Lang.t("Voice chat"),
                    on || Ui.inRect(mouseX, mouseY, tabX(i), tabY(), 100, 20));
        }
        int bx = controlRight() - BTN_W;
        for (int id : rows()) {
            int r = rowOf(id);
            int ry = rowY(r);
            switch (id) {
                case LANG -> {
                    drawRowLabel(graphics, Lang.t("Language"), r);
                    Ui.button(graphics, bx, ry + 4, BTN_W, BTN_H, languageLabel(), Ui.inRect(mouseX, mouseY, bx, ry + 4, BTN_W, BTN_H));
                }
                case MENU_KEY -> {
                    drawRowLabel(graphics, Lang.t("Menu key"), r);
                    String l = listening == 1 ? Lang.tr("ui.presskey") : NenkoClient.OPEN_GUI_KEY.getTranslatedKeyMessage().getString();
                    Ui.button(graphics, bx, ry + 4, BTN_W, BTN_H, l, listening == 1 || Ui.inRect(mouseX, mouseY, bx, ry + 4, BTN_W, BTN_H));
                }
                case FRIENDS_KEY_ROW -> {
                    drawRowLabel(graphics, Lang.t("Friends key"), r);
                    String l = listening == 2 ? Lang.tr("ui.presskey") : NenkoClient.FRIENDS_KEY.getTranslatedKeyMessage().getString();
                    Ui.button(graphics, bx, ry + 4, BTN_W, BTN_H, l, listening == 2 || Ui.inRect(mouseX, mouseY, bx, ry + 4, BTN_W, BTN_H));
                }
                case ANIM -> {
                    drawRowLabel(graphics, Lang.t("Menu animation"), r);
                    Ui.toggle(graphics, controlRight() - SWITCH_W, ry + 5, SWITCH_W, SWITCH_H, ClientSettings.menuAnimations);
                }
                case MIC -> {
                    drawRowLabel(graphics, Lang.t("Call microphone"), r);
                    int mx0 = controlRight() - MIC_W;
                    Ui.button(graphics, mx0, ry + 4, MIC_W, BTN_H, this.font.plainSubstrByWidth(ClientSettings.micLabel(), MIC_W - 10),
                            Ui.inRect(mouseX, mouseY, mx0, ry + 4, MIC_W, BTN_H));
                }
                case PTT -> {
                    drawRowLabel(graphics, Lang.t("Push to talk"), r);
                    Ui.toggle(graphics, controlRight() - SWITCH_W, ry + 5, SWITCH_W, SWITCH_H, ClientSettings.pushToTalk);
                }
                case PTT_KEY -> {
                    drawRowLabel(graphics, Lang.t("Push-to-talk key"), r);
                    String l = listening == 3 ? Lang.tr("ui.presskey") : NenkoClient.CALL_PTT_KEY.getTranslatedKeyMessage().getString();
                    Ui.button(graphics, bx, ry + 4, BTN_W, BTN_H, l, listening == 3 || Ui.inRect(mouseX, mouseY, bx, ry + 4, BTN_W, BTN_H));
                }
                case DND -> {
                    drawRowLabel(graphics, Lang.t("Do not disturb (calls)"), r);
                    Ui.toggle(graphics, controlRight() - SWITCH_W, ry + 5, SWITCH_W, SWITCH_H, ClientSettings.dnd);
                }
                default -> {
                }
            }
        }

        Ui.button(graphics, backX(), backY(), BACK_W, BACK_H, Lang.tr("ui.back"),
                Ui.inRect(mouseX, mouseY, backX(), backY(), BACK_W, BACK_H));

        if (langOpen) {
            int lx = controlRight() - BTN_W;
            int ly = rowY(0) + 4 + BTN_H + 2;
            int n = Lang.ENABLED.size() + 1;
            Ui.draw9(graphics, Ui.PANEL, lx, ly, BTN_W, n * MIC_ITEM_H + 4);
            Ui.draw9(graphics, Ui.PANEL_O, lx, ly, BTN_W, n * MIC_ITEM_H + 4);
            for (int i = 0; i < n; i++) {
                int iy = ly + 2 + i * MIC_ITEM_H;
                if (Ui.inRect(mouseX, mouseY, lx + 2, iy, BTN_W - 4, MIC_ITEM_H)) {
                    graphics.fill(lx + 2, iy, lx + BTN_W - 2, iy + MIC_ITEM_H, 0x33FFFFFF);
                }
                Lang.Language lg = i == 0 ? null : Lang.ENABLED.get(i - 1);
                String label = lg == null ? "Auto (" + NAMES[Lang.fromMinecraftCode(Minecraft.getInstance().getLanguageManager().getSelected()).ordinal()] + ")"
                        : NAMES[lg.ordinal()];
                graphics.drawString(this.font, label, lx + 6, iy + 4, Lang.getOverride() == lg ? Theme.ACCENT : Theme.TEXT);
            }
        }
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
        return Math.max(2, rowY(Math.max(0, rowOf(MIC))) + 4 - n * MIC_ITEM_H - 6);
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

        if (langOpen) {
            int ly = rowY(0) + 4 + BTN_H + 2;
            int n = Lang.ENABLED.size() + 1;
            if (event.button() == 0 && Ui.inRect(mx, my, bx, ly, BTN_W, n * MIC_ITEM_H + 4)) {
                int i = (int) ((my - ly - 2) / MIC_ITEM_H);
                if (i >= 0 && i < n) {
                    Lang.setOverride(i == 0 ? null : Lang.ENABLED.get(i - 1));
                    NenkoConfig.save(NenkoClient.MODULES);
                }
            }
            langOpen = false;
            return true;
        }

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
        for (int i = 0; i < 2; i++) {
            if (event.button() == 0 && Ui.inRect(mx, my, tabX(i), tabY(), 100, 20)) {
                tab = i;
                return true;
            }
        }
        for (int id : rows()) {
            int r = rowOf(id);
            int ry = rowY(r);
            boolean onButton = Ui.inRect(mx, my, bx, ry + 4, BTN_W, BTN_H);
            boolean onRow = event.button() == 0 && Ui.inRect(mx, my, panelX() + 8, ry, PANEL_W - 16, ROW_H);
            switch (id) {
                case LANG -> {
                    if (onButton) {
                        langOpen = true;
                        return true;
                    }
                }
                case MENU_KEY -> {
                    if (event.button() == 0 && onButton) {
                        listening = 1;
                        return true;
                    }
                }
                case FRIENDS_KEY_ROW -> {
                    if (event.button() == 0 && onButton) {
                        listening = 2;
                        return true;
                    }
                }
                case PTT_KEY -> {
                    if (event.button() == 0 && onButton) {
                        listening = 3;
                        return true;
                    }
                }
                case MIC -> {
                    if (event.button() == 0 && Ui.inRect(mx, my, controlRight() - MIC_W, ry + 4, MIC_W, BTN_H)) {
                        micList = ClientSettings.micChoices();
                        micOpen = true;
                        return true;
                    }
                }
                case PTT -> {
                    if (onRow) {
                        ClientSettings.pushToTalk = !ClientSettings.pushToTalk;
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                }
                case DND -> {
                    if (onRow) {
                        ClientSettings.dnd = !ClientSettings.dnd;
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                }
                case ANIM -> {
                    if (onRow) {
                        ClientSettings.menuAnimations = !ClientSettings.menuAnimations;
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                }
                default -> {
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (langOpen && event.key() == GLFW.GLFW_KEY_ESCAPE) {
            langOpen = false;
            return true;
        }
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
