package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.HudWidget;
import pl.nenko.client.module.Module;

import java.util.ArrayList;
import java.util.List;

/**
 * Menu Nenko Client (Right Shift): duzy panel na srodku, a wokol niego widac gre.
 * Po lewej logo i zakladki, po prawej siatka kafelkow:
 * na gorze nazwa, pod nia ikona, na samym dole przelacznik.
 */
public class ClickGuiScreen extends Screen {
    private static final int TAB_W = 62;
    private static final int LOGO_W = 96;
    private static final net.minecraft.resources.Identifier LOGO = net.minecraft.resources.Identifier.fromNamespaceAndPath(
            NenkoClient.MOD_ID, "textures/gui/logo.png");
    private static final int PROF_W = 24;
    private static final int EDIT_W = 24;
    private static final int GEAR_W = 24;
    private static final int FRIENDS_W = 24;
    private static final int REPLAY_W = 24;
    private static final int GALLERY_W = 24;
    private static final int PAD = 12;
    private static final int GAP = 8;
    private static final int GRID_TOP = 46;
    private static final int PREF_TILE_W = 120;
    private static final int MIN_TILE_W = 72;
    private static final int MAX_TILE_W = 140;
    private static final int MIN_TILE_H = 80;
    private static final int MAX_TILE_H = 120;
    private static final int TOGGLE_W = 40;
    private static final int TOGGLE_H = 14;

    private static final String[] TAB_KEYS = {"ui.tab.all", "ui.tab.hud", "ui.tab.tools"};
    private static final int TAB_COUNT = TAB_KEYS.length;

    private static String tabName(int index) {
        return Lang.tr(TAB_KEYS[index]);
    }

    /** Zapamietana zakladka (zostaje po ponownym otwarciu menu). */
    private static int tab = 0;

    /** Zapytanie z pola wyszukiwania (puste = zwykle zakladki). */
    private static String query = "";

    private EditBox search;
    private int sbx;
    private int sby;
    private int sbw;

    private final long openTime = System.currentTimeMillis();

    private final Screen parent;

    public ClickGuiScreen() {
        this(null);
    }

    /** parent: ekran, do ktorego wracamy po zamknieciu (np. menu glowne Nenko); null = wyjscie z menu. */
    public ClickGuiScreen(Screen parent) {
        super(Component.literal("Nenko Client"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }


    private record Grid(int cols, int tileW, int tileH, int x, int y) {
    }

    // panel zajmuje wiekszosc ekranu, z marginesem po bokach
    private int panelX() {
        return Math.max(4, this.width / 20);
    }

    private int panelY() {
        return Math.max(4, this.height / 20);
    }

    private int panelW() {
        return this.width - panelX() * 2;
    }

    private int panelH() {
        return this.height - panelY() * 2;
    }

    @Override
    protected void init() {
        int rw = this.width;
        int rh = this.height;
        this.width = FixedScale.vw();
        this.height = FixedScale.vh();
        try {
            initScaled();
        } finally {
            this.width = rw;
            this.height = rh;
        }
    }

    private void initScaled() {
        layoutSearch();
        // wlasna ramka (rysowana w render); pole tekstowe bez ramki, wewnatrz niej
        search = new EditBox(this.font, sbx + 9, sby + 5, sbw - 18, 10,
                Component.literal("Search"));
        search.setBordered(false);
        search.setHint(Component.literal(Lang.t("Search...")));
        search.setMaxLength(24);
        search.setValue(query);
        search.setResponder(value -> query = value);
        this.addWidget(search);
        this.setInitialFocus(search);
    }

    /** Pole szukania konczy sie przed przyciskami paska; liczone co klatke, bo przycisk Replay pojawia sie od razu. */
    private void layoutSearch() {
        int w = Math.min(130, Math.max(50, searchRight() - searchLeftMin()));
        sbx = searchRight() - w;
        sby = panelY() + 11;
        sbw = w;
        if (search != null) {
            search.setX(sbx + 9);
            search.setWidth(sbw - 18);
        }
    }

    private List<Module> visible() {
        List<Module> result = new ArrayList<>();
        String needle = query.trim().toLowerCase(java.util.Locale.ROOT);
        for (Module module : NenkoClient.MODULES.getModules()) {
            if (!needle.isEmpty()) {
                // wyszukiwanie dziala na wszystkich funkcjach, niezaleznie od zakladki
                if (module.getName().toLowerCase(java.util.Locale.ROOT).contains(needle)
                        || module.getId().contains(needle)) {
                    result.add(module);
                }
                continue;
            }
            boolean hud = module instanceof HudWidget;
            if (tab == 0 || (tab == 1 && hud) || (tab == 2 && !hud)) {
                result.add(module);
            }
        }
        return result;
    }

    private int rowsFor(int count, int cols) {
        return Math.max(1, (count + cols - 1) / cols);
    }

    private Grid grid(int count) {
        int left = panelX() + PAD;
        int top = panelY() + GRID_TOP;
        int availW = panelX() + panelW() - PAD - left;
        int availH = panelY() + panelH() - PAD - top;

        int cols = Math.max(1, Math.min(Math.max(1, count), (availW + GAP) / (PREF_TILE_W + GAP)));
        // jesli rzedy sie nie mieszcza, zmniejszamy kafelki i dodajemy kolumny
        while (cols < count
                && rowsFor(count, cols) * (MIN_TILE_H + GAP) - GAP > availH
                && (availW - cols * GAP) / (cols + 1) >= MIN_TILE_W) {
            cols++;
        }
        int rows = rowsFor(count, cols);
        int tileW = Math.min(MAX_TILE_W, (availW - (cols - 1) * GAP) / cols);
        int tileH = Math.max(MIN_TILE_H, Math.min(MAX_TILE_H, (availH - (rows - 1) * GAP) / rows));
        return new Grid(cols, tileW, tileH, left, top);
    }

    // ---------- gorny pasek: logo, zakladki, wyszukiwarka, przyciski ----------

    private int barY() {
        return panelY() + 10;
    }

    private int gearX() {
        return panelX() + panelW() - PAD - GEAR_W;
    }

    private int editX() {
        return gearX() - 6 - EDIT_W;
    }

    private int profX() {
        return editX() - 6 - PROF_W;
    }

    private int friendsX() {
        return profX() - 6 - FRIENDS_W;
    }

    private int replayX() {
        return friendsX() - 6 - REPLAY_W;
    }

    private String barTip;
    private int barTipX;
    private int barTipY;

    /** Przycisk paska z ikona pixel-art w kolorze akcentu; podpis pojawia sie po najechaniu. */
    private void barIcon(GuiGraphics g, String key, int x, int y, int mouseX, int mouseY, String label) {
        boolean hover = Ui.inRect(mouseX, mouseY, x, y, 24, 20);
        Ui.draw9(g, hover ? Ui.BTN_HOVER : Ui.BTN, x, y, 24, 20);
        Ui.draw9(g, hover ? Ui.BTN_O_HOVER : Ui.BTN_O, x, y, 24, 20);
        Icons.draw(g, key, x + (24 - 14) / 2, y + 3, 14, Theme.TEXT);
        if (hover) {
            barTip = label;
            barTipX = x;
            barTipY = y + 24;
        }
    }

    private int galleryX() {
        return (replayShown() ? replayX() : friendsX()) - 6 - GALLERY_W;
    }

    private boolean galleryShown() {
        return true;
    }

    private boolean replayShown() {
        return pl.nenko.client.module.impl.ReplayModule.active();
    }

    private boolean cosmeticsShown() {
        return pl.nenko.client.CapeManager.ownsSelf() && Minecraft.getInstance().level == null;
    }

    private int cosmeticsX() {
        return galleryX() - 6 - 24;
    }

    private int searchRight() {
        return (cosmeticsShown() ? cosmeticsX() : galleryShown() ? galleryX() : replayShown() ? replayX() : friendsX()) - 8;
    }

    private int tabX(int index) {
        return panelX() + PAD + LOGO_W + index * (TAB_W + 2);
    }

    private int searchLeftMin() {
        return tabX(TAB_COUNT) + 6;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        float s = FixedScale.s();
        int rw = this.width;
        int rh = this.height;
        this.width = FixedScale.vw();
        this.height = FixedScale.vh();
        graphics.pose().pushMatrix();
        graphics.pose().scale(s, s);
        try {
            renderScaled(graphics, (int) (mouseX / s), (int) (mouseY / s), delta);
        } finally {
            graphics.pose().popMatrix();
            this.width = rw;
            this.height = rh;
        }
    }

    private void renderScaled(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // lekkie przyciemnienie gry w tle - nadal widac, co sie dzieje
        graphics.fill(0, 0, this.width, this.height, 0x44000000);

        int px = panelX();
        int py = panelY();
        int pw = panelW();
        int ph = panelH();
        Ui.draw9(graphics, Ui.PANEL, px, py, pw, ph);
        Ui.draw9(graphics, Ui.PANEL_O, px, py, pw, ph);

        drawTopBar(graphics, mouseX, mouseY);

        List<Module> list = visible();

        // animacja wejscia kafelkow (lekki wjazd z dolu)
        float t = Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
        int offset = pl.nenko.client.ClientSettings.menuAnimations ? Math.round((1 - t) * (1 - t) * 14) : 0;

        Grid grid = grid(list.size());
        for (int i = 0; i < list.size(); i++) {
            int x = grid.x() + (i % grid.cols()) * (grid.tileW() + GAP);
            int y = grid.y() + (i / grid.cols()) * (grid.tileH() + GAP);
            drawTile(graphics, list.get(i), x, y + offset, grid.tileW(), grid.tileH(), mouseX, mouseY);
        }
        layoutSearch();
        Ui.draw9(graphics, Ui.BTN, sbx, sby, sbw, 18);
        if (search.isFocused()) {
            Ui.draw9(graphics, Ui.BTN_O, sbx, sby, sbw, 18);
        }
        if (pl.nenko.client.ClientSettings.minecraftFont) {
            search.render(graphics, mouseX, mouseY, delta);
        } else {
            NenkoFont.drawInput(graphics, this.font, search, Lang.t("Search..."), sbx + 9, sby + 5, sbw - 18);
        }
    }

    private void drawTopBar(GuiGraphics graphics, int mouseX, int mouseY) {
        int px = panelX();
        int py = panelY();
        int y = barY();
        barTip = null;

        // logo
        graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pl.nenko.client.Theme.tex(LOGO), px + PAD, py + 9, 0f, 0f,
                LOGO_W, LOGO_W * 340 / 1358, 1358, 340, 1358, 340);

        // zakladki
        for (int i = 0; i < TAB_COUNT; i++) {
            int x = tabX(i);
            boolean selected = i == tab && query.isBlank();
            boolean hovered = Ui.inRect(mouseX, mouseY, x, y, TAB_W, 20);
            if (selected || hovered) {
                Ui.draw9(graphics, Ui.TAB, x, y, TAB_W, 20);
            }
            if (selected) {
                graphics.fill(x + 8, y + 18, x + TAB_W - 8, y + 20, Theme.ACCENT);
            }
            Ui.centeredText(graphics, tabName(i), x + TAB_W / 2, y + 6, 1.0f, selected ? Theme.ACCENT : Theme.TEXT);
        }

        // profile, edytor HUD, ustawienia klienta
        pl.nenko.client.NenkoNet.FriendsData fd = pl.nenko.client.NenkoNet.friends();
        int pending = pl.nenko.client.ClientSettings.hideFriendRequests ? 0 : fd.incoming().size();
        for (pl.nenko.client.NenkoNet.Friend f : fd.friends()) {
            pending += f.unread();
        }
        barIcon(graphics, "friends", friendsX(), y, mouseX, mouseY, Lang.tr("ui.friends", "Friends"));
        if (pending > 0) {
            String n = String.valueOf(pending);
            int bw = NenkoFont.width(this.font, n) + 4;
            int bx = friendsX() + FRIENDS_W - bw + 1;
            graphics.fill(bx, y - 3, bx + bw, y + 8, 0xFFE53935);
            NenkoFont.draw(graphics, this.font, n, bx + 2, y - 2, 0xFFFFFFFF);
        }
        if (replayShown()) {
            boolean rh = Ui.inRect(mouseX, mouseY, replayX(), y, REPLAY_W, 20);
            Ui.draw9(graphics, rh ? Ui.BTN_HOVER : Ui.BTN, replayX(), y, REPLAY_W, 20);
            Ui.draw9(graphics, rh ? Ui.BTN_O_HOVER : Ui.BTN_O, replayX(), y, REPLAY_W, 20);
            Icons.draw(graphics, "replay", replayX() + (REPLAY_W - 14) / 2, y + 3, 14, Theme.TEXT);
        }
        if (cosmeticsShown()) {
            barIcon(graphics, "cosmetics", cosmeticsX(), y, mouseX, mouseY, Lang.t("Wardrobe"));
        }
        if (galleryShown()) {
            barIcon(graphics, "gallery", galleryX(), y, mouseX, mouseY, Lang.t("Screenshots"));
        }
        barIcon(graphics, "profiles", profX(), y, mouseX, mouseY, Lang.tr("ui.profiles", "Profiles"));
        barIcon(graphics, "edithud", editX(), y, mouseX, mouseY, Lang.tr("ui.edithud"));
        boolean gearHover = Ui.inRect(mouseX, mouseY, gearX(), y, GEAR_W, 20);
        Ui.draw9(graphics, gearHover ? Ui.BTN_HOVER : Ui.BTN, gearX(), y, GEAR_W, 20);
        Ui.draw9(graphics, gearHover ? Ui.BTN_O_HOVER : Ui.BTN_O, gearX(), y, GEAR_W, 20);
        Icons.draw(graphics, "settings", gearX() + (GEAR_W - 14) / 2, y + 3, 14, Theme.TEXT);

        // linia pod paskiem
        graphics.fill(px + PAD, py + GRID_TOP - 8, px + panelW() - PAD, py + GRID_TOP - 7, 0x33FFFFFF);
        if (barTip != null) {
            int tw = NenkoFont.width(this.font, barTip);
            int tx = Math.max(4, Math.min(barTipX, this.width - tw - 8));
            graphics.fill(tx - 3, barTipY - 2, tx + tw + 3, barTipY + 10, 0xF0101014);
            NenkoFont.draw(graphics, this.font, barTip, tx, barTipY, Theme.TEXT);
        }
    }

    private void drawTile(GuiGraphics graphics, Module module, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean hovered = Ui.inRect(mouseX, mouseY, x, y, w, h);
        boolean locked = module.isBlocked();
        boolean on = module.isEnabledRaw() && !locked;
        hovered = hovered && !locked;

        Ui.draw9(graphics, hovered ? Ui.TILE_HOVER : Ui.TILE, x, y, w, h);
        if (on || hovered) {
            Ui.draw9(graphics, on ? Ui.TILE_O_ON : Ui.TILE_O_HOVER, x, y, w, h);
        }
        if (!module.getSettings().isEmpty()) {
            // trzy kropki = ta funkcja ma ustawienia
            NenkoFont.draw(graphics, this.font, "...", x + w - 16, y + 8, Theme.MUTED);
        }

        // nazwa na gorze (zmniejszana, jesli sie nie miesci)
        String name = module.getName();
        float nameScale = Math.min(1.0f, (w - 8) / (float) NenkoFont.width(this.font, name));
        Ui.centeredText(graphics, name, x + w / 2, y + 9, nameScale, Theme.TEXT);

        // przelacznik na samym dole
        int tw = TOGGLE_W;
        int th = TOGGLE_H;
        int tx = x + (w - tw) / 2;
        int ty = y + h - th - 6;
        Ui.toggle(graphics, tx, ty, tw, th, on);

        // ikona wysrodkowana miedzy nazwa a przelacznikiem
        int spaceTop = y + 26;
        int space = ty - 4 - spaceTop;
        int size = Math.max(12, Math.min(40, space));
        Icons.draw(graphics, module.getId(), x + (w - size) / 2, spaceTop + (space - size) / 2, size,
                on ? Theme.ACCENT : Theme.OFF);
        if (locked) {
            graphics.fill(x, y, x + w, y + h, 0xB0101014);
            Ui.centeredText(graphics, Lang.t("Disabled by server"), x + w / 2, y + h / 2 - 4,
                    Math.min(0.85f, (w - 8) / (float) NenkoFont.width(this.font, Lang.t("Disabled by server"))), Theme.MUTED);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int rw = this.width;
        int rh = this.height;
        this.width = FixedScale.vw();
        this.height = FixedScale.vh();
        try {
            return clickScaled(event, doubleClick);
        } finally {
            this.width = rw;
            this.height = rh;
        }
    }

    private boolean clickScaled(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x() / FixedScale.s();
            double my = event.y() / FixedScale.s();
            int by = barY();
            // zakladki
            for (int i = 0; i < TAB_COUNT; i++) {
                if (Ui.inRect(mx, my, tabX(i), by, TAB_W, 20)) {
                    tab = i;
                    if (!query.isEmpty()) {
                        query = "";
                        search.setValue("");
                    }
                    return true;
                }
            }
            if (Ui.inRect(mx, my, friendsX(), by, FRIENDS_W, 20)) {
                Minecraft.getInstance().setScreen(new FriendsScreen(this));
                return true;
            }
            if (cosmeticsShown() && Ui.inRect(mx, my, cosmeticsX(), by, 24, 20)) {
                Minecraft.getInstance().setScreen(new WardrobeScreen(this));
                return true;
            }
            if (galleryShown() && Ui.inRect(mx, my, galleryX(), by, GALLERY_W, 20)) {
                Minecraft.getInstance().setScreen(new GalleryScreen(this));
                return true;
            }
            if (replayShown() && Ui.inRect(mx, my, replayX(), by, REPLAY_W, 20)) {
                Minecraft.getInstance().setScreen(new ReplaysScreen(this));
                return true;
            }
            if (Ui.inRect(mx, my, profX(), by, PROF_W, 20)) {
                Minecraft.getInstance().setScreen(new ProfilesScreen(this));
                return true;
            }
            if (Ui.inRect(mx, my, editX(), by, EDIT_W, 20)) {
                Minecraft.getInstance().setScreen(new HudEditorScreen(this));
                return true;
            }
            if (Ui.inRect(mx, my, gearX(), by, GEAR_W, 20)) {
                Minecraft.getInstance().setScreen(new ClientSettingsScreen(this));
                return true;
            }
            // kafelki
            List<Module> list = visible();
            Grid grid = grid(list.size());
            for (int i = 0; i < list.size(); i++) {
                int x = grid.x() + (i % grid.cols()) * (grid.tileW() + GAP);
                int y = grid.y() + (i / grid.cols()) * (grid.tileH() + GAP);
                if (Ui.inRect(mx, my, x, y, grid.tileW(), grid.tileH())) {
                    Module module = list.get(i);
                    if (module.isBlocked()) {
                        return true;
                    }
                    int tx = x + (grid.tileW() - TOGGLE_W) / 2;
                    int ty = y + grid.tileH() - TOGGLE_H - 6;
                    boolean onSwitch = Ui.inRect(mx, my, tx - 4, ty - 4, TOGGLE_W + 8, TOGGLE_H + 8);
                    // przelacznik wlacza/wylacza, reszta kafelka otwiera ustawienia (jesli sa)
                    if (onSwitch || module.getSettings().isEmpty()) {
                        if (module instanceof pl.nenko.client.module.impl.ReplayModule
                                && pl.nenko.client.module.impl.ReplayModule.confirmEnable(this)) {
                            return true;
                        }
                        module.toggle();
                        NenkoConfig.save(NenkoClient.MODULES);
                    } else if (module instanceof pl.nenko.client.module.impl.WaypointModule) {
                        Minecraft.getInstance().setScreen(new WaypointScreen(true, this));
                    } else {
                        Minecraft.getInstance().setScreen(new ModuleSettingsScreen(module, this));
                    }
                    return true;
                }
            }
            if (search != null) {
                boolean inSearch = Ui.inRect(mx, my, sbx, sby, sbw, 18);
                search.setFocused(inSearch);
                if (inSearch) {
                    this.setFocused(search);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
