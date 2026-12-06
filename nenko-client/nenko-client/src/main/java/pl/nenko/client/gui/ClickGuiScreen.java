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
    private static final int SIDEBAR_W = 90;
    private static final int PAD = 12;
    private static final int GAP = 8;
    private static final int GRID_TOP = 40;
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

    private final long openTime = System.currentTimeMillis();

    public ClickGuiScreen() {
        super(Component.literal("Nenko Client"));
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
        int w = Math.min(130, Math.max(60, panelW() - SIDEBAR_W - 160));
        search = new EditBox(this.font, panelX() + panelW() - PAD - w, panelY() + 10, w, 18,
                Component.literal("Search"));
        search.setHint(Component.literal("Search..."));
        search.setMaxLength(24);
        search.setValue(query);
        search.setResponder(value -> query = value);
        this.addRenderableWidget(search);
        this.setInitialFocus(search);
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
        int left = panelX() + SIDEBAR_W + PAD;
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

    private int tabY(int index) {
        return panelY() + 62 + index * 24;
    }

    /** Przycisk profili nad edytorem HUD. */
    private int profilesY() {
        return panelY() + panelH() - 92;
    }

    private int editY() {
        return panelY() + panelH() - 68;
    }

    /** Przycisk ustawien klienta (zebatka) pod przyciskiem edytora HUD. */
    private int gearY() {
        return panelY() + panelH() - 44;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        // lekkie przyciemnienie gry w tle - nadal widac, co sie dzieje
        graphics.fill(0, 0, this.width, this.height, 0x44000000);

        int px = panelX();
        int py = panelY();
        int pw = panelW();
        int ph = panelH();
        Ui.draw9(graphics, Ui.PANEL, px, py, pw, ph);
        Ui.draw9(graphics, Ui.PANEL_O, px, py, pw, ph);

        drawSidebar(graphics, mouseX, mouseY);

        List<Module> list = visible();
        Ui.text(graphics, tabName(tab), px + SIDEBAR_W + PAD, py + 12, 2.0f, Theme.TEXT);

        // animacja wejscia kafelkow (lekki wjazd z dolu)
        float t = Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
        int offset = pl.nenko.client.ClientSettings.menuAnimations ? Math.round((1 - t) * (1 - t) * 14) : 0;

        Grid grid = grid(list.size());
        for (int i = 0; i < list.size(); i++) {
            int x = grid.x() + (i % grid.cols()) * (grid.tileW() + GAP);
            int y = grid.y() + (i / grid.cols()) * (grid.tileH() + GAP);
            drawTile(graphics, list.get(i), x, y + offset, grid.tileW(), grid.tileH(), mouseX, mouseY);
        }
        search.render(graphics, mouseX, mouseY, delta);
    }

    private void drawSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
        int px = panelX();
        int py = panelY();
        int ph = panelH();
        int cx = px + SIDEBAR_W / 2;

        Ui.draw9(graphics, Ui.SIDEBAR, px + 5, py + 5, SIDEBAR_W - 7, ph - 10);

        // logo
        Ui.centeredText(graphics, "NENKO", cx, py + 10, 2.0f, Theme.ACCENT);
        Ui.centeredText(graphics, "CLIENT", cx, py + 30, 1.0f, Theme.TEXT);

        // zakladki
        for (int i = 0; i < TAB_COUNT; i++) {
            int y = tabY(i);
            boolean selected = i == tab;
            boolean hovered = Ui.inRect(mouseX, mouseY, px + 6, y, SIDEBAR_W - 12, 20);
            if (selected || hovered) {
                Ui.draw9(graphics, Ui.TAB, px + 8, y, SIDEBAR_W - 18, 20);
            }
            if (selected) {
                graphics.fill(px + 8, y + 4, px + 11, y + 16, Theme.ACCENT);
            }
            graphics.drawString(this.font, tabName(i), px + 16, y + 6, selected ? Theme.ACCENT : Theme.TEXT);
        }

        // profile
        Ui.button(graphics, px + 6, profilesY(), SIDEBAR_W - 12, 20, Lang.tr("ui.profiles", "Profiles"),
                Ui.inRect(mouseX, mouseY, px + 6, profilesY(), SIDEBAR_W - 12, 20));

        // edytor HUD
        Ui.button(graphics, px + 6, editY(), SIDEBAR_W - 12, 20, Lang.tr("ui.edithud"),
                Ui.inRect(mouseX, mouseY, px + 6, editY(), SIDEBAR_W - 12, 20));

        // ustawienia klienta (jezyk, klawisz menu...)
        boolean gearHover = Ui.inRect(mouseX, mouseY, px + 6, gearY(), SIDEBAR_W - 12, 20);
        Ui.draw9(graphics, gearHover ? Ui.BTN_HOVER : Ui.BTN, px + 6, gearY(), SIDEBAR_W - 12, 20);
        Ui.draw9(graphics, gearHover ? Ui.BTN_O_HOVER : Ui.BTN_O, px + 6, gearY(), SIDEBAR_W - 12, 20);
        Icons.draw(graphics, "settings", px + 6 + (SIDEBAR_W - 12 - 14) / 2, gearY() + 3, 14, Theme.TEXT);
    }

    private void drawTile(GuiGraphics graphics, Module module, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean hovered = Ui.inRect(mouseX, mouseY, x, y, w, h);
        boolean on = module.isEnabled();

        Ui.draw9(graphics, hovered ? Ui.TILE_HOVER : Ui.TILE, x, y, w, h);
        if (on || hovered) {
            Ui.draw9(graphics, on ? Ui.TILE_O_ON : Ui.TILE_O_HOVER, x, y, w, h);
        }
        if (!module.getSettings().isEmpty()) {
            // trzy kropki = ta funkcja ma ustawienia
            graphics.drawString(this.font, "...", x + w - 16, y + 8, Theme.MUTED);
        }

        // nazwa na gorze (zmniejszana, jesli sie nie miesci)
        String name = module.getName();
        float nameScale = Math.min(1.0f, (w - 8) / (float) this.font.width(name));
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
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            int px = panelX();

            // zakladki
            for (int i = 0; i < TAB_COUNT; i++) {
                if (Ui.inRect(mx, my, px + 6, tabY(i), SIDEBAR_W - 12, 20)) {
                    tab = i;
                    return true;
                }
            }
            // profile
            if (Ui.inRect(mx, my, px + 6, profilesY(), SIDEBAR_W - 12, 20)) {
                Minecraft.getInstance().setScreen(new ProfilesScreen());
                return true;
            }
            // edytor HUD
            if (Ui.inRect(mx, my, px + 6, editY(), SIDEBAR_W - 12, 20)) {
                Minecraft.getInstance().setScreen(new HudEditorScreen());
                return true;
            }
            // ustawienia klienta
            if (Ui.inRect(mx, my, px + 6, gearY(), SIDEBAR_W - 12, 20)) {
                Minecraft.getInstance().setScreen(new ClientSettingsScreen());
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
                    int tx = x + (grid.tileW() - TOGGLE_W) / 2;
                    int ty = y + grid.tileH() - TOGGLE_H - 6;
                    boolean onSwitch = Ui.inRect(mx, my, tx - 4, ty - 4, TOGGLE_W + 8, TOGGLE_H + 8);
                    // przelacznik wlacza/wylacza, reszta kafelka otwiera ustawienia (jesli sa)
                    if (onSwitch || module.getSettings().isEmpty()) {
                        module.toggle();
                        NenkoConfig.save(NenkoClient.MODULES);
                    } else if (module instanceof pl.nenko.client.module.impl.WaypointModule) {
                        Minecraft.getInstance().setScreen(new WaypointScreen(true));
                    } else {
                        Minecraft.getInstance().setScreen(new ModuleSettingsScreen(module));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
