package pl.nenko.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Borderless;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;

/**
 * Ogolne ustawienia klienta (zebatka w menu): jedna strona podzielona na kategorie (General, Friends,
 * Performance), ulozone w dwoch kolumnach. Klawisz zmieniasz klikajac w niego i naciskajac nowy
 * (albo przycisk myszy); Esc anuluje. Wiersz z klawiszem pokazuje sie tylko, gdy jego funkcja jest wlaczona.
 */
public class ClientSettingsScreen extends Screen {
    private static final int PAD = 14;
    private static final int ROW_H = 18;
    private static final int HEAD_H = 15;
    private static final int BTN_H = 14;
    private static final int SWITCH_W = 30;
    private static final int SWITCH_H = 12;
    private static final int BOX_W = 44;
    private static final int BACK_W = 80;
    private static final int BACK_H = 18;
    private static final int TOP = 44;
    private static final int ITEM_H = 13;
    private static final int MIC_MAX = 10;
    private static final float LABEL_SCALE = 0.9f;

    /** Nazwy jezykow w ich wlasnych jezykach, w kolejnosci Lang.Language. */
    private static final String[] NAMES = {"English", "Polski", "Español", "Русский", "Deutsch", "Français",
            "Italiano", "中文", "हिन्दी", "العربية", "বাংলা", "Português", "Bahasa Indonesia", "日本語", "Türkçe",
            "Українська", "Română"};

    private static final int LANG = 0;
    private static final int MENU_KEY = 1;
    private static final int FRIENDS_KEY_ROW = 2;
    private static final int ANIM = 3;
    private static final int SHOT = 4;
    private static final int SRV = 5;
    private static final int FONT = 6;
    private static final int BORDERLESS = 7;
    private static final int MIC = 10;
    private static final int PTT = 11;
    private static final int NOISE = 13;
    private static final int PTT_KEY = 12;
    private static final int HIDE_REQUESTS = 14;
    private static final int EMOTE_KEY_ROW = 15;
    private static final int MENU_PAUSE = 16;
    private static final int DIST = 19;
    private static final int THEME = 17;
    /** Wyrozniony przycisk synchronizacji ustawien w naglowku okna. */
    private static final int SYNC_H = 22;
    private static final int SYNC_BADGE = 18;
    private static final int SYNC_SW = 24;
    private static final long SYNC_ANIM_MS = 900;
    /** Moment wlaczenia synchronizacji (start jednorazowej animacji obrotu i polysku). */
    private long syncAnimStart;
    /** Kolory pol wyboru motywu: zielony i czarny. */
    private static final int[] THEME_COLORS = {0xFF2ECC71, 0xFF000000};
    private static final int DYN = 20;
    private static final int NOROT = 81;
    private static final int BGLOAD = 82;
    private static final int DYN_INACTIVE = 21;
    private static final int DYN_MIN = 22;

    private record Cell(int id, int x, int y, int w) {
    }

    private record Head(String title, int x, int y, int w) {
    }

    /** 0 = nic, 1 = klawisz menu, 2 = klawisz znajomych, 3 = klawisz push-to-talk. */
    private int listening;
    private final pl.nenko.client.KeyCombos.Capture capture = new pl.nenko.client.KeyCombos.Capture();
    private boolean micOpen;
    private boolean langOpen;
    private java.util.List<String> micList = java.util.List.of();
    private final java.util.List<Cell> cells = new java.util.ArrayList<>();
    private final java.util.List<Head> heads = new java.util.ArrayList<>();
    private int panelH = 200;
    private int panelY;
    private EditBox inactiveBox;
    private EditBox minimizedBox;

    private final Screen parent;

    public ClientSettingsScreen() {
        this(null);
    }

    public ClientSettingsScreen(Screen parent) {
        super(Component.literal("Nenko Client"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        NenkoConfig.save(NenkoClient.MODULES);
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    protected void init() {
        inactiveBox = fpsBox(ClientSettings.dynFpsInactive, true);
        minimizedBox = fpsBox(ClientSettings.dynFpsMinimized, false);
        this.addWidget(inactiveBox);
        this.addWidget(minimizedBox);
    }

    private EditBox fpsBox(int value, boolean inactive) {
        EditBox box = new EditBox(this.font, -1000, -1000, BOX_W, 14, Component.literal("FPS"));
        box.setMaxLength(3);
        box.setFilter(s -> s.chars().allMatch(Character::isDigit));
        box.setValue(String.valueOf(value));
        box.setResponder(text -> {
            if (text.isEmpty()) {
                return;
            }
            int v = Math.max(1, Math.min(240, Integer.parseInt(text)));
            if (inactive) {
                ClientSettings.dynFpsInactive = v;
            } else {
                ClientSettings.dynFpsMinimized = v;
            }
            NenkoConfig.save(NenkoClient.MODULES);
        });
        return box;
    }

    // ---------- uklad ----------

    private int panelW() {
        return Math.min(this.width - 12, 540);
    }

    private int panelX() {
        return (this.width - panelW()) / 2;
    }

    private int colW() {
        return (panelW() - PAD * 3) / 2;
    }

    private int ctrlW(Cell c) {
        return Math.min(c.id() == MIC ? 150 : 120, c.w() / 2 + 10);
    }

    private int ctrlX(Cell c) {
        return c.x() + c.w() - 6 - ctrlW(c);
    }

    private java.util.List<Object[]> sections() {
        java.util.List<Object[]> s = new java.util.ArrayList<>();
        // klawisz kola emotek tylko dla tych, ktorzy moga ich uzywac
        int[] general = Borderless.nativeSupport() ? new int[] {LANG, THEME, MENU_KEY, FRIENDS_KEY_ROW, ANIM, FONT, SHOT, SRV, BGLOAD, MENU_PAUSE} : new int[] {LANG, THEME, MENU_KEY, FRIENDS_KEY_ROW, ANIM, FONT, SHOT, SRV, BGLOAD, BORDERLESS, MENU_PAUSE};
        if (pl.nenko.client.CapeManager.ownsSelf()) {
            java.util.List<Integer> ids = new java.util.ArrayList<>(java.util.Arrays.stream(general).boxed().toList());
            ids.add(ids.indexOf(FRIENDS_KEY_ROW) + 1, EMOTE_KEY_ROW);
            general = ids.stream().mapToInt(Integer::intValue).toArray();
        }
        s.add(new Object[] {Lang.t("General"), general});
        java.util.List<Integer> voice = new java.util.ArrayList<>(java.util.List.of(MIC, NOISE, PTT));
        if (ClientSettings.pushToTalk) {
            voice.add(PTT_KEY);
        }
        voice.add(HIDE_REQUESTS);
        s.add(new Object[] {Lang.t("Friends"), voice.stream().mapToInt(Integer::intValue).toArray()});
        java.util.List<Integer> perf = new java.util.ArrayList<>(java.util.List.of(DIST, DYN, NOROT));
        if (ClientSettings.dynamicFps) {
            perf.add(DYN_INACTIVE);
            perf.add(DYN_MIN);
        }
        s.add(new Object[] {Lang.t("Performance"), perf.stream().mapToInt(Integer::intValue).toArray()});
        return s;
    }

    /** Ustawia kategorie w dwoch kolumnach; wysokosc panelu wynika z zawartosci. */
    private void layout() {
        for (int pass = 0; pass < 2; pass++) {
            cells.clear();
            heads.clear();
            int[] colY = {panelY + TOP, panelY + TOP};
            for (Object[] section : sections()) {
                int col = colY[0] <= colY[1] ? 0 : 1;
                int x = panelX() + PAD + col * (colW() + PAD);
                heads.add(new Head((String) section[0], x, colY[col], colW()));
                int y = colY[col] + HEAD_H;
                for (int id : (int[]) section[1]) {
                    cells.add(new Cell(id, x, y, colW()));
                    y += ROW_H;
                }
                colY[col] = y + 8;
            }
            panelH = Math.min(this.height - 8, Math.max(colY[0], colY[1]) - panelY + BACK_H + 22);
            panelY = Math.max(4, (this.height - panelH) / 2);
        }
    }

    private int backX() {
        return panelX() + (panelW() - BACK_W) / 2;
    }

    private int backY() {
        return panelY + panelH - BACK_H - 10;
    }

    private Cell cell(int id) {
        for (Cell c : cells) {
            if (c.id() == id) {
                return c;
            }
        }
        return null;
    }

    private static String languageLabel() {
        Lang.Language chosen = Lang.getOverride();
        return chosen == null ? "Auto (" + NAMES[Lang.current().ordinal()] + ")" : NAMES[chosen.ordinal()];
    }

    private String labelOf(int id) {
        return switch (id) {
            case LANG -> Lang.t("Language");
            case THEME -> Lang.t("Theme");
            case MENU_KEY -> Lang.t("Menu key");
            case FRIENDS_KEY_ROW -> Lang.t("Friends key");
            case EMOTE_KEY_ROW -> Lang.t("Emote wheel key");
            case ANIM -> Lang.t("Menu animation");
            case SHOT -> Lang.t("Screenshot manager");
            case BORDERLESS -> Lang.t("Borderless fullscreen");
            case SRV -> Lang.t("Server preview in Direct Connection");
            case FONT -> Lang.t("Minecraft font in menus");
            case MIC -> Lang.t("Call microphone");
            case NOISE -> Lang.t("Noise suppression");
            case MENU_PAUSE -> Lang.t("Pause singleplayer in menus");
            case PTT -> Lang.t("Push to talk");
            case PTT_KEY -> Lang.t("Push-to-talk key");
            case HIDE_REQUESTS -> Lang.t("Hide friend requests");
            case DIST -> Lang.t("Distance limits");
            case NOROT -> Lang.t("No texture rotation");
            case BGLOAD -> Lang.t("No loading screen");
            case DYN -> Lang.t("Dynamic FPS");
            case DYN_INACTIVE -> Lang.t("FPS when window is inactive");
            default -> Lang.t("FPS when minimized");
        };
    }

    private int swatchX(Cell c, int i) {
        return c.x() + c.w() - 6 - (THEME_COLORS.length - i) * (BTN_H + 6) + 6;
    }

    private String syncLabel() {
        return Lang.t("Settings sync");
    }

    private int syncW() {
        return 3 + SYNC_BADGE + 6 + NenkoFont.width(this.font, syncLabel()) + 8 + SYNC_SW + 6;
    }

    private int syncX() {
        return panelX() + PAD * 2 + colW() * 2 - syncW();
    }

    /** Wlaczenie wymaga potwierdzenia z opisem, co to robi; wylaczenie dziala od razu. */
    /** Karta synchronizacji: krecaca sie ikona, przelacznik i pulsujaca poswiata; obrot i polysk tylko raz po wlaczeniu. */
    private void drawSync(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = syncX();
        int y = panelY + 9;
        int w = syncW();
        boolean on = ClientSettings.shareSettings;
        boolean over = Ui.inRect(mouseX, mouseY, x, y, w, SYNC_H);
        long now = System.currentTimeMillis();
        if (!Theme.black) {
            // Poswiata tylko w zielonym motywie (w czarnym bylaby jak biala obramowka).
            float pulse = 0.5f + 0.5f * (float) Math.sin(now / 420.0);
            int glow = over ? 0x60 : (int) ((on ? 0x28 : 0x14) + pulse * (on ? 0x30 : 0x1C));
            Ui.draw9Tinted(graphics, Ui.PILL, x - 2, y - 2, w + 4, SYNC_H + 4, glow << 24 | 0x2ECC71);
        }
        int card = Theme.black ? (over ? 0xFF2C2C32 : 0xFF202024) : (over ? 0xFF193626 : 0xFF11261B);
        Ui.draw9Tinted(graphics, Ui.PILL, x, y, w, SYNC_H, card);

        // Jednorazowo po wlaczeniu: ukosny polysk przez karte i pelny obrot ikony.
        float anim = (now - syncAnimStart) / (float) SYNC_ANIM_MS;
        boolean animating = on && anim >= 0f && anim < 1f;
        if (animating) {
            int sweep = (int) (anim * (w + 30)) - 14;
            for (int row = 2; row < SYNC_H - 2; row++) {
                int from = x + Math.max(8, sweep - row / 2);
                int to = x + Math.min(w - 8, sweep - row / 2 + 14);
                if (to > from) {
                    graphics.fill(from, y + row, to, y + row + 1, 0x14FFFFFF);
                    if (to - from > 8) {
                        graphics.fill(from + 4, y + row, to - 4, y + row + 1, 0x14FFFFFF);
                    }
                }
            }
        }

        int badgeX = x + 3;
        int badgeY = y + (SYNC_H - SYNC_BADGE) / 2;
        Ui.draw9Tinted(graphics, Ui.PILL, badgeX, badgeY, SYNC_BADGE, SYNC_BADGE,
                on ? Theme.ACCENT : (Theme.black ? 0xFF3A3A42 : 0xFF2A4636));
        float left = 1f - anim;
        int frame = animating ? (int) ((1f - left * left * left) * Ui.SYNC_FRAMES * 2) % Ui.SYNC_FRAMES : 0;
        Ui.syncIcon(graphics, badgeX + 2, badgeY + 2, 14, frame, on ? 0xFF08140D : 0xFFE8E8EC);

        int textX = badgeX + SYNC_BADGE + 6;
        NenkoFont.draw(graphics, this.font, syncLabel(), textX, y + (SYNC_H - 8) / 2, Theme.TEXT);
        Ui.toggle(graphics, x + w - SYNC_SW - 6, y + (SYNC_H - SWITCH_H) / 2, SYNC_SW, SWITCH_H, on);
    }

    private void toggleSync() {
        if (ClientSettings.shareSettings) {
            setSync(false);
            return;
        }
        net.minecraft.client.Minecraft.getInstance().setScreen(new ConfirmScreen(this, "Settings sync",
                "New Nenko Client installations on this computer will use the game and client settings from this version.",
                "Enable", () -> setSync(true)).safe());
    }

    private void setSync(boolean on) {
        if (on) {
            syncAnimStart = System.currentTimeMillis();
        }
        ClientSettings.shareSettings = on;
        if (!on) {
            pl.nenko.client.SettingsShare.remove();
        }
        NenkoConfig.save(NenkoClient.MODULES);
    }

    private boolean isToggle(int id) {
        return id == ANIM || id == FONT || id == SHOT || id == BORDERLESS || id == SRV || id == PTT || id == NOISE || id == MENU_PAUSE || id == HIDE_REQUESTS || id == DYN || id == DIST || id == NOROT || id == BGLOAD;
    }

    private boolean toggleValue(int id) {
        return switch (id) {
            case ANIM -> ClientSettings.menuAnimations;
            case SHOT -> ClientSettings.screenshotManager;
            case BORDERLESS -> ClientSettings.borderless;
            case SRV -> ClientSettings.serverPreview;
            case FONT -> ClientSettings.minecraftFont;
            case PTT -> ClientSettings.pushToTalk;
            case NOISE -> ClientSettings.noiseSuppression;
            case MENU_PAUSE -> ClientSettings.pauseInMenus;
            case HIDE_REQUESTS -> ClientSettings.hideFriendRequests;
            case DIST -> ClientSettings.distanceLimits;
            case NOROT -> ClientSettings.noTextureRotation;
            case BGLOAD -> ClientSettings.backgroundLoading;
            default -> ClientSettings.dynamicFps;
        };
    }

    private void flip(int id) {
        switch (id) {
            case ANIM -> ClientSettings.menuAnimations = !ClientSettings.menuAnimations;
            case SHOT -> ClientSettings.screenshotManager = !ClientSettings.screenshotManager;
            case BORDERLESS -> {
                ClientSettings.borderless = !ClientSettings.borderless;
                Borderless.settingChanged();
            }
            case SRV -> ClientSettings.serverPreview = !ClientSettings.serverPreview;
            case BGLOAD -> ClientSettings.backgroundLoading = !ClientSettings.backgroundLoading;
            case FONT -> ClientSettings.minecraftFont = !ClientSettings.minecraftFont;
            case PTT -> ClientSettings.pushToTalk = !ClientSettings.pushToTalk;
            case NOISE -> ClientSettings.noiseSuppression = !ClientSettings.noiseSuppression;
            case MENU_PAUSE -> ClientSettings.pauseInMenus = !ClientSettings.pauseInMenus;
            case HIDE_REQUESTS -> ClientSettings.hideFriendRequests = !ClientSettings.hideFriendRequests;
            case DIST -> ClientSettings.distanceLimits = !ClientSettings.distanceLimits;
            case NOROT -> {
                ClientSettings.noTextureRotation = !ClientSettings.noTextureRotation;
                // przebudowa chunkow, zeby zmiana byla widoczna od razu
                if (Minecraft.getInstance().level != null) {
                    pl.nenko.client.Compat.reloadChunks();
                }
            }
            default -> ClientSettings.dynamicFps = !ClientSettings.dynamicFps;
        }
        NenkoConfig.save(NenkoClient.MODULES);
    }

    private static int keyIndex(int id) {
        return id == MENU_KEY ? 1 : id == FRIENDS_KEY_ROW ? 2 : id == EMOTE_KEY_ROW ? 4 : 3;
    }

    private String keyLabel(int id) {
        int index = keyIndex(id);
        if (listening == index) {
            return capture.isEmpty() ? Lang.tr("ui.presskey") : capture.text();
        }
        var key = id == EMOTE_KEY_ROW ? NenkoClient.EMOTE_KEY : id == MENU_KEY ? NenkoClient.OPEN_GUI_KEY : id == FRIENDS_KEY_ROW ? NenkoClient.FRIENDS_KEY : NenkoClient.CALL_PTT_KEY;
        return pl.nenko.client.KeyCombos.label(key);
    }

    // ---------- rysowanie ----------

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        finishCapture();
        layout();
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        int px = panelX();
        Ui.draw9(graphics, Ui.PANEL, px, panelY, panelW(), panelH);
        Ui.draw9(graphics, Ui.PANEL_O, px, panelY, panelW(), panelH);

        Icons.draw(graphics, "settings", px + PAD, panelY + 11, 20, Theme.ACCENT);
        Ui.text(graphics, Lang.t("Settings"), px + PAD + 28, panelY + 13, 1.8f, Theme.TEXT);

        drawSync(graphics, mouseX, mouseY);

        for (Head h : heads) {
            Ui.text(graphics, h.title(), h.x() + 2, h.y() + 2, 1.0f, Theme.ACCENT);
            graphics.fill(h.x(), h.y() + HEAD_H - 3, h.x() + h.w(), h.y() + HEAD_H - 2, 0x44FFFFFF);
        }

        boolean boxInactive = false;
        boolean boxMin = false;
        for (Cell c : cells) {
            boolean hover = Ui.inRect(mouseX, mouseY, c.x(), c.y(), c.w(), ROW_H);
            if (hover && !langOpen && !micOpen) {
                graphics.fill(c.x(), c.y(), c.x() + c.w(), c.y() + ROW_H - 1, 0x14FFFFFF);
            }
            Ui.text(graphics, labelOf(c.id()), c.x() + 6, c.y() + (ROW_H - 7) / 2, LABEL_SCALE, Theme.TEXT);
            int cy = c.y() + (ROW_H - BTN_H) / 2;
            int cw = ctrlW(c);
            int cx = ctrlX(c);
            boolean overCtrl = Ui.inRect(mouseX, mouseY, cx, cy, cw, BTN_H);
            if (isToggle(c.id())) {
                Ui.toggle(graphics, c.x() + c.w() - 6 - SWITCH_W, c.y() + (ROW_H - SWITCH_H) / 2, SWITCH_W, SWITCH_H, toggleValue(c.id()));
            } else if (c.id() == LANG) {
                Ui.valueButton(graphics, cx, cy, cw, BTN_H, languageLabel(), overCtrl || langOpen);
            } else if (c.id() == THEME) {
                for (int i = 0; i < THEME_COLORS.length; i++) {
                    int sx = swatchX(c, i);
                    boolean selected = ClientSettings.blackTheme == (i == 1);
                    boolean over = Ui.inRect(mouseX, mouseY, sx, cy, BTN_H, BTN_H);
                    // obwodka wybranego: biala; pozostale szare, zeby czarne pole bylo widac na ciemnym tle
                    Ui.draw9Tinted(graphics, Ui.KNOB, sx - 1, cy - 1, BTN_H + 2, BTN_H + 2,
                            selected ? 0xFFFFFFFF : over ? 0xFFB0B0B0 : 0xFF55555C);
                    Ui.draw9Tinted(graphics, Ui.KNOB, sx + 1, cy + 1, BTN_H - 2, BTN_H - 2, THEME_COLORS[i]);
                }
            } else if (c.id() == MIC) {
                Ui.valueButton(graphics, cx, cy, cw, BTN_H, NenkoFont.plainSubstrByWidth(this.font, ClientSettings.micLabel(), cw - 10), overCtrl || micOpen);
            } else if (c.id() == DYN_INACTIVE || c.id() == DYN_MIN) {
                EditBox box = c.id() == DYN_INACTIVE ? inactiveBox : minimizedBox;
                box.setX(c.x() + c.w() - 6 - BOX_W);
                box.setY(cy);
                NenkoFont.field(graphics, this.font, box, "");
                if (c.id() == DYN_INACTIVE) {
                    boxInactive = true;
                } else {
                    boxMin = true;
                }
            } else {
                int index = keyIndex(c.id());
                Ui.valueButton(graphics, cx, cy, cw, BTN_H, keyLabel(c.id()), listening == index || overCtrl);
            }
        }
        if (!boxInactive) {
            inactiveBox.setX(-1000);
        }
        if (!boxMin) {
            minimizedBox.setX(-1000);
        }

        Ui.button(graphics, backX(), backY(), BACK_W, BACK_H, Lang.tr("ui.back"),
                Ui.inRect(mouseX, mouseY, backX(), backY(), BACK_W, BACK_H));

        if (langOpen) {
            Cell c = cell(LANG);
            if (c != null) {
                int n = Lang.ENABLED.size() + 1;
                int lx = ctrlX(c);
                int lw = ctrlW(c);
                int ly = popupY(c, n);
                drawPopupBox(graphics, lx, ly, lw, n);
                for (int i = 0; i < n; i++) {
                    int iy = ly + 2 + i * ITEM_H;
                    if (Ui.inRect(mouseX, mouseY, lx + 2, iy, lw - 4, ITEM_H)) {
                        graphics.fill(lx + 2, iy, lx + lw - 2, iy + ITEM_H, 0x33FFFFFF);
                    }
                    Lang.Language lg = i == 0 ? null : Lang.ENABLED.get(i - 1);
                    String label = lg == null ? "Auto (" + NAMES[Lang.fromMinecraftCode(Minecraft.getInstance().getLanguageManager().getSelected()).ordinal()] + ")"
                            : NAMES[lg.ordinal()];
                    NenkoFont.draw(graphics, this.font, label, lx + 6, iy + 3, Lang.getOverride() == lg ? Theme.ACCENT : Theme.TEXT);
                }
            }
        }
        if (micOpen) {
            Cell c = cell(MIC);
            if (c != null) {
                int n = Math.min(MIC_MAX, micList.size());
                int lx = ctrlX(c);
                int lw = Math.max(ctrlW(c), 190);
                lx = Math.min(lx, this.width - lw - 4);
                int ly = popupY(c, n);
                drawPopupBox(graphics, lx, ly, lw, n);
                for (int i = 0; i < n; i++) {
                    String choice = micList.get(i);
                    int iy = ly + 2 + i * ITEM_H;
                    if (Ui.inRect(mouseX, mouseY, lx + 2, iy, lw - 4, ITEM_H)) {
                        graphics.fill(lx + 2, iy, lx + lw - 2, iy + ITEM_H, 0x33FFFFFF);
                    }
                    int color = choice.equals(ClientSettings.micDevice) ? Theme.ACCENT : Theme.TEXT;
                    NenkoFont.draw(graphics, this.font, NenkoFont.plainSubstrByWidth(this.font, ClientSettings.micLabel(choice), lw - 14),
                            lx + 6, iy + 3, color);
                }
            }
        }
    }

    private void drawPopupBox(GuiGraphics graphics, int x, int y, int w, int n) {
        Ui.draw9(graphics, Ui.PANEL, x, y, w, n * ITEM_H + 4);
        Ui.draw9(graphics, Ui.PANEL_O, x, y, w, n * ITEM_H + 4);
    }

    /** Lista rozwija sie w dol, a gdy sie nie miesci - w gore. */
    private int popupY(Cell c, int n) {
        int below = c.y() + ROW_H;
        int height = n * ITEM_H + 4;
        return below + height > this.height - 4 ? Math.max(2, c.y() - height + 2) : below;
    }

    // ---------- obsluga ----------

    private KeyMapping listeningMapping() {
        return listening == 4 ? NenkoClient.EMOTE_KEY : listening == 2 ? NenkoClient.FRIENDS_KEY
                : listening == 3 ? NenkoClient.CALL_PTT_KEY : NenkoClient.OPEN_GUI_KEY;
    }

    /** Konczy ustawianie bindu, gdy wszystkie wcisniete klawisze zostaly puszczone. */
    private void finishCapture() {
        if (listening == 0 || !capture.done()) {
            return;
        }
        capture.apply(listeningMapping());
        listening = 0;
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        NenkoConfig.save(NenkoClient.MODULES);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (listening != 0) {
            capture.add(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            return true;
        }
        double mx = event.x();
        double my = event.y();

        if (langOpen) {
            Cell c = cell(LANG);
            if (c != null && event.button() == 0) {
                int n = Lang.ENABLED.size() + 1;
                int ly = popupY(c, n);
                if (Ui.inRect(mx, my, ctrlX(c), ly, ctrlW(c), n * ITEM_H + 4)) {
                    int i = (int) ((my - ly - 2) / ITEM_H);
                    if (i >= 0 && i < n) {
                        Lang.setOverride(i == 0 ? null : Lang.ENABLED.get(i - 1));
                        NenkoConfig.save(NenkoClient.MODULES);
                    }
                }
            }
            langOpen = false;
            return true;
        }
        if (micOpen) {
            Cell c = cell(MIC);
            if (c != null && event.button() == 0) {
                int n = Math.min(MIC_MAX, micList.size());
                int lw = Math.max(ctrlW(c), 190);
                int lx = Math.min(ctrlX(c), this.width - lw - 4);
                int ly = popupY(c, n);
                if (Ui.inRect(mx, my, lx, ly, lw, n * ITEM_H + 4)) {
                    int i = (int) ((my - ly - 2) / ITEM_H);
                    if (i >= 0 && i < n) {
                        ClientSettings.micDevice = micList.get(i);
                        NenkoConfig.save(NenkoClient.MODULES);
                    }
                }
            }
            micOpen = false;
            return true;
        }

        if (event.button() == 0 && Ui.inRect(mx, my, backX(), backY(), BACK_W, BACK_H)) {
            NenkoConfig.save(NenkoClient.MODULES);
            Minecraft.getInstance().setScreen(parent);
            return true;
        }
        if (!inactiveBox.isMouseOver(mx, my) && !minimizedBox.isMouseOver(mx, my)) {
            this.setFocused(null);
        }
        if (event.button() == 0 && Ui.inRect(mx, my, syncX(), panelY + 9, syncW(), SYNC_H)) {
            toggleSync();
            return true;
        }
        for (Cell c : cells) {
            if (!Ui.inRect(mx, my, c.x(), c.y(), c.w(), ROW_H)) {
                continue;
            }
            int cy = c.y() + (ROW_H - BTN_H) / 2;
            boolean onCtrl = Ui.inRect(mx, my, ctrlX(c), cy, ctrlW(c), BTN_H);
            if (isToggle(c.id()) && event.button() == 0) {
                flip(c.id());
                return true;
            }
            if (c.id() == THEME && event.button() == 0) {
                for (int i = 0; i < THEME_COLORS.length; i++) {
                    if (Ui.inRect(mx, my, swatchX(c, i), cy, BTN_H, BTN_H)) {
                        ClientSettings.blackTheme = i == 1;
                        Theme.setBlack(ClientSettings.blackTheme);
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                }
            }
            if (c.id() == LANG && onCtrl) {
                langOpen = true;
                return true;
            }
            if (c.id() == MIC && event.button() == 0 && onCtrl) {
                micList = ClientSettings.micChoices();
                micOpen = true;
                return true;
            }
            if ((c.id() == MENU_KEY || c.id() == FRIENDS_KEY_ROW || c.id() == PTT_KEY || c.id() == EMOTE_KEY_ROW) && event.button() == 0 && onCtrl) {
                listening = keyIndex(c.id());
                capture.reset();
                return true;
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
            if (code == GLFW.GLFW_KEY_ESCAPE || (capture.isEmpty() && (code == GLFW.GLFW_KEY_DELETE || code == GLFW.GLFW_KEY_BACKSPACE))) {
                listening = 0;
            } else {
                capture.add(InputConstants.Type.KEYSYM.getOrCreate(code));
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
