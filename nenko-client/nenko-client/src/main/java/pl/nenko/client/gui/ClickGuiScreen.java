package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Icons;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.HudWidget;
import pl.nenko.client.module.Module;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pelnoekranowe menu Nenko Client (Right Shift).
 * Po lewej panel z logo i zakladkami, po prawej siatka kafelkow:
 * na gorze nazwa, pod nia ikona, na samym dole przelacznik.
 */
public class ClickGuiScreen extends Screen {
    private static final int SIDEBAR_W = 112;
    private static final int PAD = 16;
    private static final int GAP = 10;
    private static final int MIN_TILE_W = 96;
    private static final int GRID_TOP = 62;

    private static final String[] TABS = {"Wszystko", "HUD", "Funkcje"};
    private static final Map<String, String> DESCRIPTIONS = Map.of(
            "fps", "Klatki na sekundę",
            "cps", "Kliknięcia na sekundę",
            "ping", "Opóźnienie serwera",
            "keystrokes", "WASD i myszka",
            "zoom", "Przytrzymaj C",
            "fullbright", "Widać w ciemności");

    /** Zapamietana zakladka (zostaje po ponownym otwarciu menu). */
    private static int tab = 0;

    private final long openTime = System.currentTimeMillis();

    public ClickGuiScreen() {
        super(Component.literal("Nenko Client"));
    }

    private record Grid(int cols, int tileW, int tileH, int x, int y) {
    }

    private List<Module> visible() {
        List<Module> result = new ArrayList<>();
        for (Module module : NenkoClient.MODULES.getModules()) {
            boolean hud = module instanceof HudWidget;
            if (tab == 0 || (tab == 1 && hud) || (tab == 2 && !hud)) {
                result.add(module);
            }
        }
        return result;
    }

    private Grid grid(int count) {
        int left = SIDEBAR_W + PAD;
        int availW = this.width - left - PAD;
        int availH = this.height - GRID_TOP - PAD;
        int cols = Math.max(1, Math.min(Math.max(1, count), (availW + GAP) / (MIN_TILE_W + GAP)));
        int rows = Math.max(1, (count + cols - 1) / cols);
        int tileW = Math.min(150, (availW - (cols - 1) * GAP) / cols);
        int tileH = Math.max(84, Math.min(120, (availH - (rows - 1) * GAP) / rows));
        return new Grid(cols, tileW, tileH, left, GRID_TOP);
    }

    private int tabY(int index) {
        return 74 + index * 26;
    }

    private int editX() {
        return 8;
    }

    private int editY() {
        return this.height - 52;
    }

    private int editW() {
        return SIDEBAR_W - 16;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        Ui.gradient(graphics, 0, 0, this.width, this.height, Theme.BG_TOP, Theme.BG_BOTTOM);
        drawSidebar(graphics, mouseX, mouseY);

        List<Module> list = visible();
        int mainLeft = SIDEBAR_W + PAD;
        Ui.text(graphics, TABS[tab], mainLeft, 16, 1.8f, Theme.TEXT);
        Ui.text(graphics, list.size() + (list.size() == 1 ? " funkcja" : " funkcji")
                + "  -  kliknij kafelek, aby włączyć lub wyłączyć", mainLeft, 40, 1.0f, Theme.MUTED);

        // animacja wejscia kafelkow (lekki wjazd z dolu)
        float t = Math.min(1f, (System.currentTimeMillis() - openTime) / 250f);
        int offset = Math.round((1 - t) * (1 - t) * 14);

        Grid grid = grid(list.size());
        for (int i = 0; i < list.size(); i++) {
            int x = grid.x() + (i % grid.cols()) * (grid.tileW() + GAP);
            int y = grid.y() + (i / grid.cols()) * (grid.tileH() + GAP);
            drawTile(graphics, list.get(i), x, y + offset, grid.tileW(), grid.tileH(), mouseX, mouseY);
        }
    }

    private void drawSidebar(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, SIDEBAR_W, this.height, Theme.SIDEBAR);
        graphics.fill(SIDEBAR_W - 1, 0, SIDEBAR_W, this.height, Theme.ACCENT_DARK);

        // logo
        Ui.centeredText(graphics, "NENKO", SIDEBAR_W / 2, 12, 2.0f, Theme.ACCENT);
        Ui.centeredText(graphics, "C L I E N T", SIDEBAR_W / 2, 32, 1.0f, Theme.TEXT);
        Ui.centeredText(graphics, "v1.0  |  MC 1.21.11", SIDEBAR_W / 2, 48, 0.8f, Theme.MUTED);

        // zakladki
        for (int i = 0; i < TABS.length; i++) {
            int y = tabY(i);
            boolean selected = i == tab;
            boolean hovered = Ui.inRect(mouseX, mouseY, 8, y, SIDEBAR_W - 16, 22);
            if (selected || hovered) {
                graphics.fill(8, y, SIDEBAR_W - 8, y + 22, Theme.PANEL_HOVER);
            }
            if (selected) {
                graphics.fill(8, y, 11, y + 22, Theme.ACCENT);
            }
            graphics.drawString(this.font, TABS[i], 18, y + 7, selected ? Theme.ACCENT : Theme.TEXT);
        }

        // przycisk edytora HUD i podpowiedz
        Ui.button(graphics, editX(), editY(), editW(), 22, "Edytuj HUD",
                Ui.inRect(mouseX, mouseY, editX(), editY(), editW(), 22));
        Ui.centeredText(graphics, "Esc - zamknij", SIDEBAR_W / 2, this.height - 20, 1.0f, Theme.MUTED);
    }

    private void drawTile(GuiGraphics graphics, Module module, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean hovered = Ui.inRect(mouseX, mouseY, x, y, w, h);
        boolean on = module.isEnabled();

        graphics.fill(x, y, x + w, y + h, hovered ? Theme.PANEL_HOVER : Theme.PANEL_LIGHT);
        graphics.fill(x, y, x + w, y + 3, on ? Theme.ACCENT : Theme.OFF);
        if (hovered) {
            Ui.outline(graphics, x, y, w, h, Theme.ACCENT_SOFT);
        }

        // nazwa na gorze + krotki opis
        Ui.centeredText(graphics, module.getName(), x + w / 2, y + 9, 1.3f, Theme.TEXT);
        String description = DESCRIPTIONS.get(module.getId());
        if (description != null) {
            Ui.centeredText(graphics, description, x + w / 2, y + 23, 0.9f, Theme.MUTED);
        }

        // przelacznik na samym dole
        int tw = 40;
        int th = 16;
        int tx = x + (w - tw) / 2;
        int ty = y + h - th - 8;
        graphics.fill(tx, ty, tx + tw, ty + th, on ? Theme.ACCENT : Theme.OFF);
        int knobX = on ? tx + tw - th + 2 : tx + 2;
        graphics.fill(knobX, ty + 2, knobX + th - 4, ty + th - 2, Theme.TEXT);

        // ikona wysrodkowana miedzy opisem a przelacznikiem
        int spaceTop = y + 36;
        int space = ty - 4 - spaceTop;
        int pixel = Math.max(2, Math.min(5, space / Icons.SIZE));
        int size = pixel * Icons.SIZE;
        Icons.draw(graphics, module.getId(), x + (w - size) / 2, spaceTop + (space - size) / 2, pixel,
                on ? Theme.ACCENT : Theme.OFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();

            // zakladki
            for (int i = 0; i < TABS.length; i++) {
                if (Ui.inRect(mx, my, 8, tabY(i), SIDEBAR_W - 16, 22)) {
                    tab = i;
                    return true;
                }
            }
            // edytor HUD
            if (Ui.inRect(mx, my, editX(), editY(), editW(), 22)) {
                Minecraft.getInstance().setScreen(new HudEditorScreen());
                return true;
            }
            // kafelki
            List<Module> list = visible();
            Grid grid = grid(list.size());
            for (int i = 0; i < list.size(); i++) {
                int x = grid.x() + (i % grid.cols()) * (grid.tileW() + GAP);
                int y = grid.y() + (i / grid.cols()) * (grid.tileH() + GAP);
                if (Ui.inRect(mx, my, x, y, grid.tileW(), grid.tileH())) {
                    list.get(i).toggle();
                    NenkoConfig.save(NenkoClient.MODULES);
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
