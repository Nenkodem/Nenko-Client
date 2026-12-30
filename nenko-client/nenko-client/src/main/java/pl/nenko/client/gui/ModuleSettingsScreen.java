package pl.nenko.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.NumberSetting;
import pl.nenko.client.module.Setting;

import java.util.List;

/**
 * Ustawienia jednej funkcji (otwierane kliknieciem w kafelek): wlaczenie, bindy i przelaczniki.
 * Klawisz zmieniasz klikajac w jego przycisk i naciskajac nowy klawisz (albo przycisk myszy).
 * Esc anuluje, Delete / Backspace usuwa bind.
 */
public class ModuleSettingsScreen extends Screen {
    private static final int ROW_H = 20;
    /** Odstep pod wierszem "Enabled", oddzielajacy go od pozostalych ustawien. */
    private static final int GAP = 12;
    private static final int SWITCH_W = 30;
    private static final int SWITCH_H = 12;
    private static final int KEY_W = 84;
    private static final int KEY_H = 14;
    private static final int RESET_W = 32;
    private static final int RESET_H = 13;
    private static final int COLOR_W = 30;
    private static final int COLOR_H = 13;
    private static final int BACK_W = 80;
    private static final int BACK_H = 18;
    private static final int KEY_DY = (ROW_H - KEY_H) / 2;
    private static final int SW_DY = (ROW_H - SWITCH_H) / 2;
    private static final int COL_DY = (ROW_H - COLOR_H) / 2;

    private static final Identifier WHEEL = Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID,
            "textures/gui/colorwheel.png");
    private static final int POP_W = 230;
    private static final int POP_H = 162;
    private static final int WHEEL_SIZE = 100;
    private static final int SLIDER_W = 92;
    private static final int SLIDER_H = 10;

    private final Module module;
    private KeySetting listening;
    private final pl.nenko.client.KeyCombos.Capture capture = new pl.nenko.client.KeyCombos.Capture();
    /** Pole liczbowe, do ktorego wlasnie wpisujesz cyfry (null = nic nie edytujemy) i wpisany tekst. */
    private NumberSetting editing;
    private String buffer = "";
    /** Otwarty selektor koloru (kolko barw): ustawienie, ktore edytuje, i jego skladowe HSV + przezroczystosc. */
    private ColorSetting picking;
    /** Rozwinieta lista wyboru (dla ChoiceSetting) i miejsce przycisku, pod ktorym sie otwiera. */
    private ChoiceSetting openChoice;
    private int choiceX;
    private int choiceY;
    private int choiceRight;
    private float hue;
    private float sat;
    private float val;
    private float alpha;
    /** Co jest przeciagane: 0 nic, 1 kolko, 2 jasnosc, 3 przezroczystosc. */
    private int dragPart;
    private int scroll;

    private final Screen parent;

    public ModuleSettingsScreen(Module module) {
        this(module, null);
    }

    public ModuleSettingsScreen(Module module, Screen parent) {
        super(Component.literal(module.getName()));
        this.module = module;
        this.parent = parent;
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    /** Wiersz listy: zwykle ustawienie albo naglowek kategorii (header != null). */
    private record Row(Setting setting, String header) {
    }

    /** Ustawienia ogolne, a pod nimi kategorie (np. Colors) z naglowkiem; kategorie sa zawsze rozlozone. */
    private List<Row> rows() {
        List<Row> rows = new java.util.ArrayList<>();
        for (Setting setting : module.getSettings()) {
            if (setting.isVisible() && setting.getCategory() == null) {
                rows.add(new Row(setting, null));
            }
        }
        java.util.LinkedHashSet<String> categories = new java.util.LinkedHashSet<>();
        for (Setting setting : module.getSettings()) {
            if (setting.isVisible() && setting.getCategory() != null) {
                categories.add(setting.getCategory());
            }
        }
        for (String category : categories) {
            rows.add(new Row(null, category));
            for (Setting setting : module.getSettings()) {
                if (setting.isVisible() && category.equals(setting.getCategory())) {
                    rows.add(new Row(setting, null));
                }
            }
        }
        return rows;
    }

    private void drawHeader(GuiGraphics graphics, String category, int row, int mouseX, int mouseY) {
        int y = rowY(row);
        graphics.fill(rowLeft(row), y + 2, rowLeft(row) + rowW(row), y + ROW_H - 3, 0x22FFFFFF);
        NenkoFont.draw(graphics, this.font, Lang.tr("category." + category.toLowerCase(), category),
                rowLeft(row) + 6, y + 6, Theme.ACCENT);
    }

    /** Funkcje z duza liczba ustawien (np. waypointy) dostaja wieksze okno. */
    private boolean bigWindow() {
        return module.getSettings().size() > 8;
    }

    private List<Setting> settings() {
        return module.getSettings();
    }

    private int panelW() {
        return cols() == 2 ? Math.min(600, this.width - 16) : Math.min(400, this.width - 16);
    }

    /** Kilka ustawien = dwie kolumny (jesli miesci sie na ekranie). */
    private int cols() {
        return this.width - 16 >= 520 && settings().size() > 4 ? 2 : 1;
    }

    /** Indeks (w rows()), od ktorego zaczyna sie druga kolumna; wolimy cieciew miejscu naglowka kategorii. */
    private int splitAt() {
        List<Row> rows = rows();
        int half = (rows.size() + 1) / 2;
        int best = half;
        int bestDist = Integer.MAX_VALUE;
        for (int k = 1; k < rows.size(); k++) {
            if (rows.get(k).header() != null && Math.abs(k - half) < bestDist && Math.abs(k - half) <= 3) {
                best = k;
                bestDist = Math.abs(k - half);
            }
        }
        return best;
    }

    private int perColRows() {
        int n = rows().size();
        return cols() == 1 ? n : Math.max(splitAt(), n - splitAt());
    }

    private int colOf(int row) {
        return row == 0 || cols() == 1 ? 0 : (row - 1 >= splitAt() ? 1 : 0);
    }

    private int rowInCol(int row) {
        return row == 0 ? 0 : (colOf(row) == 1 ? row - 1 - splitAt() : row - 1);
    }

    private int rowLeft(int row) {
        if (row == 0 || cols() == 1) {
            return panelX() + 8;
        }
        int cw = (panelW() - 16) / 2;
        return panelX() + 8 + colOf(row) * cw + (colOf(row) == 1 ? 6 : 0);
    }

    private int rowW(int row) {
        if (row == 0 || cols() == 1) {
            return panelW() - 16;
        }
        return (panelW() - 16) / 2 - 6;
    }

    /** Wysokosc wszystkich wierszy ustawien. */
    private int contentH() {
        return ROW_H + GAP + perColRows() * ROW_H;
    }

    /** Stala wysokosc okna; gdy ustawien jest wiecej, lista sie przewija. */
    private int panelH() {
        return Math.max(140, Math.min(this.height - 12, 44 + warningH() + contentH() + 36 + 6));
    }

    /** Ostrzezenie nad ustawieniami (tylko Replay), zawiniete do szerokosci okna. */
    private List<net.minecraft.util.FormattedCharSequence> warning() {
        if (!(module instanceof pl.nenko.client.module.impl.ReplayModule)) {
            return List.of();
        }
        return NenkoFont.split(this.font, Lang.t("Warning: while enabled, Replay can cost FPS even when you are not recording. If you rarely use it, turn it off for smoother gameplay."), panelW() - 36);
    }

    private int warningH() {
        int lines = warning().size();
        return lines == 0 ? 0 : lines * 10 + 12;
    }

    private int viewTop() {
        return panelY() + 38 + warningH();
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
        if (index == 0) {
            return viewTop() - scroll;
        }
        return viewTop() + ROW_H + GAP + rowInCol(index) * ROW_H - scroll;
    }

    private int controlRight(int row) {
        return rowLeft(row) + rowW(row) - 8;
    }

    private int backX() {
        return panelX() + (panelW() - BACK_W) / 2;
    }

    private int backY() {
        return panelY() + panelH() - BACK_H - 10;
    }

    /** Konczy ustawianie bindu, gdy wszystkie wcisniete klawisze zostaly puszczone. */
    private void finishCapture() {
        if (listening == null || !capture.done()) {
            return;
        }
        capture.apply(listening.getKey());
        listening = null;
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        NenkoConfig.save(NenkoClient.MODULES);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        finishCapture();
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        int px = panelX();
        int py = panelY();
        int pw = panelW();
        int ph = panelH();
        Ui.draw9(graphics, Ui.PANEL, px, py, pw, ph);
        Ui.draw9(graphics, Ui.PANEL_O, px, py, pw, ph);

        // naglowek: ikona + nazwa
        Icons.draw(graphics, module.getId(), px + 12, py + 9, 20, Theme.ACCENT);
        Ui.text(graphics, module.getName(), px + 38, py + 12, 1.7f, Theme.TEXT);

        List<net.minecraft.util.FormattedCharSequence> warning = warning();
        if (!warning.isEmpty()) {
            graphics.fill(px + 10, py + 36, px + pw - 10, py + 36 + warning.size() * 10 + 8, 0x33FFB020);
            for (int i = 0; i < warning.size(); i++) {
                NenkoFont.draw(graphics, this.font, warning.get(i), px + 18, py + 40 + i * 10, 0xFFFFC14D);
            }
        }

        scroll = Math.max(0, Math.min(scroll, maxScroll()));
        graphics.enableScissor(px, viewTop(), px + pw, viewBottom());

        // wiersz 0: wlaczenie funkcji
        drawRowLabel(graphics, Lang.tr("ui.enabled"), 0);
        drawSwitch(graphics, controlRight(0) - SWITCH_W, rowY(0) + SW_DY, module.isEnabled());

        // linia oddzielajaca wlaczenie funkcji od ustawien
        graphics.fill(panelX() + 8, rowY(0) + ROW_H + GAP / 2, panelX() + panelW() - 8, rowY(0) + ROW_H + GAP / 2 + 1, 0x44FFFFFF);

        // pozostale ustawienia
        List<Row> rows = rows();
        for (int i = 0; i < rows.size(); i++) {
            Row entry = rows.get(i);
            int row = i + 1;
            if (entry.header() != null) {
                drawHeader(graphics, entry.header(), row, mouseX, mouseY);
                continue;
            }
            Setting setting = entry.setting();
            drawRowLabel(graphics, setting.getLabel(), row);
            if (setting instanceof BoolSetting bool) {
                drawSwitch(graphics, controlRight(row) - SWITCH_W, rowY(row) + SW_DY, bool.get());
            } else if (setting instanceof ColorSetting color) {
                // jedno pole z aktualnym kolorem: klik otwiera kolko barw
                int cx = controlRight(row) - COLOR_W;
                int cy = rowY(row) + COL_DY;
                boolean hovered = Ui.inRect(mouseX, mouseY, cx, cy, COLOR_W, COLOR_H);
                Ui.draw9Tinted(graphics, Ui.KNOB, cx, cy, COLOR_W, COLOR_H, 0xFF3A3A3A);
                Ui.draw9Tinted(graphics, Ui.KNOB, cx, cy, COLOR_W, COLOR_H, color.get());
                Ui.outline(graphics, cx - 2, cy - 2, COLOR_W + 4, COLOR_H + 4, hovered ? Theme.ACCENT : Theme.TEXT);
                if (!color.isDefault()) {
                    drawReset(graphics, cx - RESET_W - 10, rowY(row) + COL_DY, mouseX, mouseY);
                }
            } else if (setting instanceof NumberSetting number) {
                int bx = controlRight(row) - KEY_W;
                int by = rowY(row) + KEY_DY;
                boolean active = number == editing;
                Ui.button(graphics, bx, by, KEY_W, KEY_H, "", Ui.inRect(mouseX, mouseY, bx, by, KEY_W, KEY_H) || active);
                if (!number.isDefault()) {
                    drawReset(graphics, bx - RESET_W - 6, by, mouseX, mouseY);
                }
                String shown = active && !buffer.isEmpty() ? buffer : String.valueOf(number.get());
                int color = active && buffer.isEmpty() ? Theme.MUTED : Theme.TEXT;
                NenkoFont.draw(graphics, this.font, shown, bx + (KEY_W - NenkoFont.width(this.font, shown)) / 2, by + (KEY_H - 8) / 2,
                        color);
            } else if (setting instanceof ChoiceSetting choice) {
                int bx = controlRight(row) - KEY_W;
                int by = rowY(row) + KEY_DY;
                Ui.valueButton(graphics, bx, by, KEY_W, KEY_H, choice.getValueLabel(),
                        Ui.inRect(mouseX, mouseY, bx, by, KEY_W, KEY_H) || choice == openChoice);
                int ax = bx + KEY_W - 11;
                int ay = by + (KEY_H - 3) / 2;
                graphics.fill(ax, ay, ax + 7, ay + 1, Theme.MUTED);
                graphics.fill(ax + 1, ay + 1, ax + 6, ay + 2, Theme.MUTED);
                graphics.fill(ax + 2, ay + 2, ax + 5, ay + 3, Theme.MUTED);
            } else if (setting instanceof pl.nenko.client.module.ActionSetting action) {
                int bx = controlRight(row) - KEY_W;
                int by = rowY(row) + KEY_DY;
                Ui.button(graphics, bx, by, KEY_W, KEY_H, action.getButtonLabel(),
                        Ui.inRect(mouseX, mouseY, bx, by, KEY_W, KEY_H));
            } else if (setting instanceof KeySetting key) {
                int bx = controlRight(row) - KEY_W;
                int by = rowY(row) + KEY_DY;
                boolean hovered = Ui.inRect(mouseX, mouseY, bx, by, KEY_W, KEY_H);
                String label = key != listening ? key.getKeyName()
                        : capture.isEmpty() ? Lang.tr("ui.presskey") : capture.text();
                Ui.valueButton(graphics, bx, by, KEY_W, KEY_H, label, hovered || key == listening);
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

        if (picking != null) {
            drawPicker(graphics, mouseX, mouseY);
        }
        if (openChoice != null) {
            drawChoiceList(graphics, mouseX, mouseY);
        }
    }

    // ---------- rozwijana lista wyboru ----------

    private int choiceListW() {
        int w = KEY_W;
        for (int i = 0; i < openChoice.size(); i++) {
            w = Math.max(w, NenkoFont.width(this.font, openChoice.labelAt(i)) + 20);
        }
        return w;
    }

    private int choiceListX() {
        return choiceRight - choiceListW();
    }

    private int choiceListH() {
        return openChoice.size() * KEY_H + 4;
    }

    private int choiceListY() {
        int below = choiceY + KEY_H + 2;
        return below + choiceListH() > this.height - 4 ? choiceY - choiceListH() - 2 : below;
    }

    private void drawChoiceList(GuiGraphics graphics, int mouseX, int mouseY) {
        pl.nenko.client.Compat.nextStratum(graphics);
        int w = choiceListW();
        int x = choiceListX();
        int y = choiceListY();
        Ui.draw9(graphics, Ui.PANEL, x - 2, y - 2, w + 4, choiceListH() + 4);
        Ui.draw9(graphics, Ui.PANEL_O, x - 2, y - 2, w + 4, choiceListH() + 4);
        for (int i = 0; i < openChoice.size(); i++) {
            int iy = y + 2 + i * KEY_H;
            boolean hov = Ui.inRect(mouseX, mouseY, x, iy, w, KEY_H);
            boolean sel = i == openChoice.selectedIndex();
            if (hov) {
                graphics.fill(x + 2, iy, x + w - 2, iy + KEY_H, 0x33FFFFFF);
            }
            NenkoFont.draw(graphics, this.font, openChoice.labelAt(i), x + 10, iy + (KEY_H - 8) / 2,
                    sel ? Theme.ACCENT : Theme.TEXT);
        }
    }

    // ---------- selektor koloru ----------

    private int popX() {
        return (this.width - POP_W) / 2;
    }

    private int popY() {
        return (this.height - POP_H) / 2;
    }

    private int wheelX() {
        return popX() + 12;
    }

    private int wheelY() {
        return popY() + 28;
    }

    private int sliderX() {
        return popX() + 126;
    }

    private int valY() {
        return popY() + 68;
    }

    private int alphaY() {
        return popY() + 94;
    }

    private int popDoneX() {
        return popX() + (POP_W - 80) / 2;
    }

    private int popDoneY() {
        return popY() + POP_H - 28;
    }

    private static int hsv(float h, float s, float v) {
        float c = v * s;
        float hh = (h % 1f) * 6f;
        float x = c * (1 - Math.abs(hh % 2 - 1));
        float r = 0;
        float g = 0;
        float b = 0;
        if (hh < 1) {
            r = c;
            g = x;
        } else if (hh < 2) {
            r = x;
            g = c;
        } else if (hh < 3) {
            g = c;
            b = x;
        } else if (hh < 4) {
            g = x;
            b = c;
        } else if (hh < 5) {
            r = x;
            b = c;
        } else {
            r = c;
            b = x;
        }
        float m = v - c;
        return (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
    }

    private void openPicker(ColorSetting color) {
        picking = color;
        int argb = color.get();
        float r = ((argb >> 16) & 0xFF) / 255f;
        float g = ((argb >> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        val = max;
        sat = max == 0 ? 0 : d / max;
        float h;
        if (d == 0) {
            h = 0;
        } else if (max == r) {
            h = ((g - b) / d) % 6f;
        } else if (max == g) {
            h = (b - r) / d + 2;
        } else {
            h = (r - g) / d + 4;
        }
        hue = ((h / 6f) % 1f + 1f) % 1f;
        alpha = ((argb >>> 24) & 0xFF) / 255f;
    }

    private void applyPicker() {
        int argb = (Math.round(alpha * 255) << 24) | hsv(hue, sat, val);
        picking.set(argb);
    }

    private void closePicker() {
        picking = null;
        dragPart = 0;
        NenkoConfig.save(NenkoClient.MODULES);
    }

    /** Przeciaganie w selektorze: aktualizuje wybrana skladowa na podstawie pozycji kursora. */
    private void dragPicker(double mx, double my) {
        if (dragPart == 1) {
            double dx = mx - (wheelX() + WHEEL_SIZE / 2.0);
            double dy = my - (wheelY() + WHEEL_SIZE / 2.0);
            double r = Math.min(1.0, Math.hypot(dx, dy) / (WHEEL_SIZE / 2.0));
            hue = (float) (((Math.atan2(dy, dx) / (2 * Math.PI)) % 1.0 + 1.0) % 1.0);
            sat = (float) r;
        } else if (dragPart == 2) {
            val = (float) Math.max(0, Math.min(1, (mx - sliderX()) / SLIDER_W));
        } else if (dragPart == 3) {
            alpha = (float) Math.max(0, Math.min(1, (mx - sliderX()) / SLIDER_W));
        } else {
            return;
        }
        applyPicker();
    }

    private void drawChecker(GuiGraphics graphics, int x, int y, int w, int h) {
        for (int cx = 0; cx < w; cx += 4) {
            for (int cy = 0; cy < h; cy += 4) {
                int c = ((cx / 4 + cy / 4) % 2 == 0) ? 0xFF8A8A8A : 0xFF5A5A5A;
                graphics.fill(x + cx, y + cy, x + Math.min(w, cx + 4), y + Math.min(h, cy + 4), c);
            }
        }
    }

    private void drawSliderKnob(GuiGraphics graphics, int x, int y) {
        Ui.draw9Tinted(graphics, Ui.KNOB, x - 3, y - 2, 6, SLIDER_H + 4, 0xFF000000);
        Ui.draw9Tinted(graphics, Ui.KNOB, x - 2, y - 1, 4, SLIDER_H + 2, 0xFFFFFFFF);
    }

    private void drawPicker(GuiGraphics graphics, int mouseX, int mouseY) {
        pl.nenko.client.Compat.nextStratum(graphics);
        if (dragPart != 0) {
            dragPicker(mouseX, mouseY);
        }
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        int x0 = popX();
        int y0 = popY();
        Ui.draw9(graphics, Ui.PANEL, x0, y0, POP_W, POP_H);
        Ui.draw9(graphics, Ui.PANEL_O, x0, y0, POP_W, POP_H);
        NenkoFont.draw(graphics, this.font, picking.getLabel(), x0 + 12, y0 + 11, Theme.TEXT);

        // kolko barw: odcien = kat, nasycenie = odleglosc od srodka; jasnosc przyciemnia obrazek
        int shade = Math.round(val * 255);
        Ui.blitTinted(graphics, WHEEL, wheelX(), wheelY(), WHEEL_SIZE, WHEEL_SIZE, 256,
                0xFF000000 | (shade << 16) | (shade << 8) | shade);
        double angle = hue * 2 * Math.PI;
        int mx = (int) Math.round(wheelX() + WHEEL_SIZE / 2.0 + Math.cos(angle) * sat * WHEEL_SIZE / 2.0);
        int my = (int) Math.round(wheelY() + WHEEL_SIZE / 2.0 + Math.sin(angle) * sat * WHEEL_SIZE / 2.0);
        Ui.draw9Tinted(graphics, Ui.KNOB, mx - 5, my - 5, 10, 10, 0xFF000000);
        Ui.draw9Tinted(graphics, Ui.KNOB, mx - 4, my - 4, 8, 8, 0xFFFFFFFF);
        Ui.draw9Tinted(graphics, Ui.KNOB, mx - 3, my - 3, 6, 6, 0xFF000000 | hsv(hue, sat, val));

        // podglad aktualnego koloru (z przezroczystoscia)
        int sx = sliderX();
        drawChecker(graphics, sx, y0 + 28, SLIDER_W, 24);
        graphics.fill(sx, y0 + 28, sx + SLIDER_W, y0 + 52, picking.get());
        Ui.outline(graphics, sx - 1, y0 + 27, SLIDER_W + 2, 26, Theme.TEXT);

        // jasnosc: od czerni do pelnego koloru
        NenkoFont.draw(graphics, this.font, Lang.t("Brightness"), sx, valY() - 11, Theme.MUTED);
        int full = hsv(hue, sat, 1f);
        for (int i = 0; i < SLIDER_W; i++) {
            float t = i / (float) (SLIDER_W - 1);
            graphics.fill(sx + i, valY(), sx + i + 1, valY() + SLIDER_H, 0xFF000000 | Ui.lerpColor(0xFF000000,
                    0xFF000000 | full, t));
        }
        drawSliderKnob(graphics, sx + Math.round(val * (SLIDER_W - 1)), valY());

        // przezroczystosc
        NenkoFont.draw(graphics, this.font, Lang.t("Opacity"), sx, alphaY() - 11, Theme.MUTED);
        drawChecker(graphics, sx, alphaY(), SLIDER_W, SLIDER_H);
        int solid = hsv(hue, sat, val);
        for (int i = 0; i < SLIDER_W; i++) {
            int a = Math.round(i / (float) (SLIDER_W - 1) * 255);
            graphics.fill(sx + i, alphaY(), sx + i + 1, alphaY() + SLIDER_H, (a << 24) | solid);
        }
        drawSliderKnob(graphics, sx + Math.round(alpha * (SLIDER_W - 1)), alphaY());

        Ui.button(graphics, popDoneX(), popDoneY(), 80, 18, Lang.tr("ui.done"),
                Ui.inRect(mouseX, mouseY, popDoneX(), popDoneY(), 80, 18));
    }

    private boolean pickerClicked(double mx, double my) {
        if (Ui.inRect(mx, my, popDoneX(), popDoneY(), 80, 18) || !Ui.inRect(mx, my, popX(), popY(), POP_W, POP_H)) {
            closePicker();
            return true;
        }
        double cx = wheelX() + WHEEL_SIZE / 2.0;
        double cy = wheelY() + WHEEL_SIZE / 2.0;
        if (Math.hypot(mx - cx, my - cy) <= WHEEL_SIZE / 2.0 + 3) {
            dragPart = 1;
        } else if (Ui.inRect(mx, my, sliderX() - 4, valY() - 3, SLIDER_W + 8, SLIDER_H + 6)) {
            dragPart = 2;
        } else if (Ui.inRect(mx, my, sliderX() - 4, alphaY() - 3, SLIDER_W + 8, SLIDER_H + 6)) {
            dragPart = 3;
        }
        dragPicker(mx, my);
        return true;
    }

    private void drawReset(GuiGraphics graphics, int x, int y, int mouseX, int mouseY) {
        Ui.button(graphics, x, y, RESET_W, RESET_H, Lang.t("Reset"), Ui.inRect(mouseX, mouseY, x, y, RESET_W, RESET_H));
    }

    /** Zatwierdza wpisana liczbe (pusty tekst zostawia dotychczasowa wartosc) i zapisuje config. */
    private void commitEdit() {
        if (editing != null && !buffer.isEmpty()) {
            try {
                editing.set(Integer.parseInt(buffer));
            } catch (NumberFormatException ignored) {
                // zostaje stara wartosc
            }
            NenkoConfig.save(NenkoClient.MODULES);
        }
        editing = null;
        buffer = "";
    }

    private void drawRowLabel(GuiGraphics graphics, String label, int row) {
        int y = rowY(row);
        graphics.fill(rowLeft(row), y + ROW_H - 2, rowLeft(row) + rowW(row), y + ROW_H - 1, 0x22FFFFFF);
        Ui.text(graphics, label, rowLeft(row) + 6, y + 6, 0.9f, Theme.TEXT);
    }

    private void drawSwitch(GuiGraphics graphics, int x, int y, boolean on) {
        Ui.toggle(graphics, x, y, SWITCH_W, SWITCH_H, on);
    }

    private void bind(KeySetting setting, InputConstants.Key key) {
        KeyMapping mapping = setting.getKey();
        mapping.setKey(key);
        pl.nenko.client.KeyCombos.set(mapping, List.of(key));
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        NenkoConfig.save(NenkoClient.MODULES);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (openChoice != null) {
            if (event.button() == 0) {
                int w = choiceListW();
                int x = choiceListX();
                int y = choiceListY();
                for (int i = 0; i < openChoice.size(); i++) {
                    if (Ui.inRect(event.x(), event.y(), x, y + 2 + i * KEY_H, w, KEY_H)) {
                        openChoice.selectIndex(i);
                        NenkoConfig.save(NenkoClient.MODULES);
                        break;
                    }
                }
            }
            openChoice = null;
            return true;
        }
        // podczas ustawiania bindu kazdy klik myszy staje sie nowym klawiszem
        if (listening != null) {
            capture.add(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            return true;
        }

        if (picking != null) {
            return event.button() != 0 || pickerClicked(event.x(), event.y());
        }
        if (editing != null) {
            commitEdit();
        }

        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();

            if (Ui.inRect(mx, my, backX(), backY(), BACK_W, BACK_H)) {
                Minecraft.getInstance().setScreen(parent);
                return true;
            }

            // wiersze ustawien reaguja tylko na klik wewnatrz widocznego obszaru
            if (my < viewTop() || my >= viewBottom()) {
                return super.mouseClicked(event, doubleClick);
            }

            // wiersz 0: wlaczenie funkcji (caly wiersz jest klikalny)
            if (Ui.inRect(mx, my, rowLeft(0), rowY(0), rowW(0), ROW_H)) {
                if (module instanceof pl.nenko.client.module.impl.ReplayModule
                        && pl.nenko.client.module.impl.ReplayModule.confirmEnable(this)) {
                    return true;
                }
                if (!module.isBlocked()) {
                    module.toggle();
                }
                NenkoConfig.save(NenkoClient.MODULES);
                return true;
            }

            List<Row> rows = rows();
            for (int i = 0; i < rows.size(); i++) {
                Row entry = rows.get(i);
                int y = rowY(i + 1);
                if (entry.header() != null) {
                    continue;
                }
                Setting setting = entry.setting();
                if (setting instanceof BoolSetting bool) {
                    if (Ui.inRect(mx, my, rowLeft(i + 1), y, rowW(i + 1), ROW_H)) {
                        bool.toggle();
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                } else if (setting instanceof ColorSetting color) {
                    if (!color.isDefault()
                            && Ui.inRect(mx, my, controlRight(i + 1) - COLOR_W - RESET_W - 10, y + COL_DY, RESET_W, RESET_H)) {
                        color.reset();
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                    if (Ui.inRect(mx, my, controlRight(i + 1) - COLOR_W - 2, y + COL_DY - 2, COLOR_W + 4, COLOR_H + 4)) {
                        openPicker(color);
                        return true;
                    }
                } else if (setting instanceof NumberSetting number) {
                    if (!number.isDefault()
                            && Ui.inRect(mx, my, controlRight(i + 1) - KEY_W - RESET_W - 6, y + KEY_DY, RESET_W, RESET_H)) {
                        number.reset();
                        NenkoConfig.save(NenkoClient.MODULES);
                        return true;
                    }
                    if (Ui.inRect(mx, my, rowLeft(i + 1), y, rowW(i + 1), ROW_H)) {
                        editing = number;
                        buffer = "";
                        return true;
                    }
                } else if (setting instanceof ChoiceSetting choice) {
                    if (Ui.inRect(mx, my, rowLeft(i + 1), y, rowW(i + 1), ROW_H)) {
                        openChoice = choice;
                        choiceX = controlRight(i + 1) - KEY_W;
                        choiceRight = controlRight(i + 1);
                        choiceY = y + KEY_DY;
                        return true;
                    }
                } else if (setting instanceof pl.nenko.client.module.ActionSetting action) {
                    if (Ui.inRect(mx, my, controlRight(i + 1) - KEY_W, y + KEY_DY, KEY_W, KEY_H)) {
                        action.run();
                        return true;
                    }
                } else if (setting instanceof KeySetting key) {
                    if (Ui.inRect(mx, my, controlRight(i + 1) - KEY_W, y + KEY_DY, KEY_W, KEY_H)) {
                        listening = key;
                        capture.reset();
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragPart != 0) {
            dragPart = 0;
            NenkoConfig.save(NenkoClient.MODULES);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (picking != null) {
            return true;
        }
        if (maxScroll() > 0) {
            scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY) * 16));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (openChoice != null) {
            openChoice = null;
            return true;
        }
        if (editing != null) {
            int code = event.key();
            if (code == GLFW.GLFW_KEY_ENTER || code == GLFW.GLFW_KEY_KP_ENTER || code == GLFW.GLFW_KEY_ESCAPE) {
                commitEdit();
            } else if (code == GLFW.GLFW_KEY_BACKSPACE) {
                if (!buffer.isEmpty()) {
                    buffer = buffer.substring(0, buffer.length() - 1);
                }
            } else if (buffer.length() < 6 && code >= GLFW.GLFW_KEY_0 && code <= GLFW.GLFW_KEY_9) {
                buffer += (char) ('0' + code - GLFW.GLFW_KEY_0);
            } else if (buffer.length() < 6 && code >= GLFW.GLFW_KEY_KP_0 && code <= GLFW.GLFW_KEY_KP_9) {
                buffer += (char) ('0' + code - GLFW.GLFW_KEY_KP_0);
            }
            return true;
        }
        if (picking != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE || event.key() == GLFW.GLFW_KEY_ENTER) {
                closePicker();
            }
            return true;
        }
        if (listening != null) {
            int code = event.key();
            if (code == GLFW.GLFW_KEY_ESCAPE) {
                // anuluj, bez zmiany bindu
                listening = null;
            } else if (capture.isEmpty() && (code == GLFW.GLFW_KEY_DELETE || code == GLFW.GLFW_KEY_BACKSPACE)) {
                bind(listening, InputConstants.UNKNOWN);
                listening = null;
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
