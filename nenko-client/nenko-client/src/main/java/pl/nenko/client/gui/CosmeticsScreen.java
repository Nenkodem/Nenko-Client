package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.CapeManager;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Emotes;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.NenkoNet;
import pl.nenko.client.Theme;

/**
 * Kosmetyki: po lewej posiadane rzeczy (peleryna i emotki), kazda pokazana na skinie gracza,
 * po prawej duzy podglad wybranej i przycisk Zaloz / Zdejmij. Jako sklep pokazuje wszystkie rzeczy
 * kazdemu, na razie bez sprzedazy.
 */
public class CosmeticsScreen extends Screen {
    private static final int PAD = 16;
    private static final int COLS = 5;
    private static final int GAP = 8;

    /** Wybrana rzecz: 0 = peleryna, dalej emotki w kolejnosci z Emotes.Emote. */
    private int selected;
    /** Kategoria: 0 = wszystko, 1 = peleryny, 2 = emotki. */
    private int category;
    /** Otwarty wybor miejsca na kole dla wybranej emotki. */
    private boolean picking;
    private int pickHovered = -1;
    private long pickHoveredAt;
    /** Obrot duzego podgladu mysza. */
    private float spin;
    /** Ikonki kategorii (9x9): kratka, peleryna, tanczacy ludzik. */
    private static final String[][] ICONS = {
            {"####.####", "####.####", "####.####", "####.####", ".........", "####.####", "####.####", "####.####",
                    "####.####"},
            {"..#####..", "..#####..", ".#######.", ".#######.", ".#######.", ".#######.", "#########", "#########",
                    "#########"},
            {"...##....", "#..##..#.", ".#....#..", "..####...", "...##....", "...##....", "..#..#...", ".#....#..",
                    "#......#."},
    };
    private int hovered = -1;
    private long hoveredAt;
    private final long openedAt = System.nanoTime();

    private final Screen parent;
    private final boolean shop;

    public CosmeticsScreen(Screen parent) {
        this(parent, false);
    }

    private CosmeticsScreen(Screen parent, boolean shop) {
        super(Component.literal(shop ? "Shop" : "Cosmetics"));
        this.parent = parent;
        this.shop = shop;
    }

    public static CosmeticsScreen shop(Screen parent) {
        return new CosmeticsScreen(parent, true);
    }

    private String heading() {
        return Lang.t(shop ? "Shop" : "Cosmetics");
    }

    private int pw() {
        return Math.min(this.width - 40, 880);
    }

    private int ph() {
        return Math.min(this.height - 40, 480);
    }

    private int px() {
        return (this.width - pw()) / 2;
    }

    private int py() {
        return (this.height - ph()) / 2;
    }

    private int prevW() {
        return Math.min(260, pw() * 34 / 100);
    }

    private int prevX() {
        return px() + pw() - PAD - prevW();
    }

    private int btnY() {
        return py() + ph() - PAD - 34;
    }

    private static int items() {
        return 1 + Emotes.Emote.values().length;
    }

    private int cardW() {
        return (prevX() - PAD - (px() + PAD) - (COLS - 1) * GAP) / COLS;
    }

    private int cardH() {
        int rows = (items() + COLS - 1) / COLS;
        return Math.min((ph() - 48 - PAD - (rows - 1) * GAP) / rows, cardW() * 3 / 2);
    }

    private int cardX(int i) {
        return px() + PAD + (i % COLS) * (cardW() + GAP);
    }

    private int cardY(int i) {
        return py() + 48 + (i / COLS) * (cardH() + GAP);
    }

    /** Rzeczy widoczne w wybranej kategorii. */
    private int[] shown() {
        int from = category == 2 ? 1 : 0;
        int to = category == 1 ? 1 : items();
        int[] out = new int[to - from];
        for (int i = 0; i < out.length; i++) {
            out[i] = from + i;
        }
        return out;
    }

    private int cardAt(double mx, double my) {
        int[] shown = shown();
        for (int i = 0; i < shown.length; i++) {
            if (Ui.inRect(mx, my, cardX(i), cardY(i), cardW(), cardH())) {
                return shown[i];
            }
        }
        return -1;
    }

    private int tabX(int i) {
        return px() + PAD + Math.round(NenkoFont.width(this.font, heading()) * 1.6f) + 16 + i * 32;
    }

    private int tabY() {
        return py() + 10;
    }

    private EmoteRing picker() {
        return new EmoteRing(px() + pw() / 2, py() + ph() / 2, Math.min(pw(), ph()) - 16);
    }

    private static boolean equipped(int item) {
        return item == 0 ? ClientSettings.capeOn : Emotes.equipped(Emotes.Emote.values()[item - 1]);
    }

    private static float loop(long since, Emotes.Emote emote) {
        return ((System.nanoTime() - since) / 1.0e9f) % emote.seconds;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        float sc = FixedScale.s();
        int rw = this.width;
        int rh = this.height;
        this.width = FixedScale.vw();
        this.height = FixedScale.vh();
        graphics.pose().pushMatrix();
        graphics.pose().scale(sc, sc);
        try {
            renderScaled(graphics, (int) (mouseX / sc), (int) (mouseY / sc), delta);
        } finally {
            graphics.pose().popMatrix();
            this.width = rw;
            this.height = rh;
        }
    }

    /** Czy lewy przycisk jest trzymany (GLFW bezposrednio; uchwyt okna wg typu, bo nazwy sa zamienione). */
    private static boolean leftDown() {
        try {
            Object window = Minecraft.getInstance().getWindow();
            for (java.lang.reflect.Method m : window.getClass().getMethods()) {
                if (m.getParameterCount() == 0 && m.getReturnType() == long.class) {
                    return org.lwjgl.glfw.GLFW.glfwGetMouseButton((Long) m.invoke(window), 0) == 1;
                }
            }
        } catch (Throwable ignored) {
        }
        return Minecraft.getInstance().mouseHandler.isLeftPressed();
    }

    private boolean dragging;
    private int lastMx;

    private void renderScaled(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (dragging) {
            if (leftDown()) {
                spin += (mouseX - lastMx) * 1.5f;
                lastMx = mouseX;
            } else {
                dragging = false;
            }
        }
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), pw(), ph());
        Ui.text(graphics, heading(), px() + PAD, py() + 14, 1.6f, Theme.TEXT);
        if (!shop && !CapeManager.ownsSelf()) {
            NenkoFont.draw(graphics, this.font, Lang.t("You don't have any cosmetics yet."), px() + PAD, py() + 54,
                    Theme.MUTED);
            return;
        }
        for (int i = 0; i < ICONS.length; i++) {
            Ui.nenkoButton(graphics, tabX(i), tabY(), 28, 24, "",
                    !picking && Ui.inRect(mouseX, mouseY, tabX(i), tabY(), 28, 24), i == category);
            for (int row = 0; row < 9; row++) {
                for (int col = 0; col < 9; col++) {
                    if (ICONS[i][row].charAt(col) == '#') {
                        int ix = tabX(i) + 5 + col * 2;
                        int iy = tabY() + 3 + row * 2;
                        graphics.fill(ix, iy, ix + 2, iy + 2, i == category ? 0xFF39E58A : 0xFFFFFFFF);
                    }
                }
            }
        }

        int now = picking ? -1 : cardAt(mouseX, mouseY);
        if (now != hovered) {
            hovered = now;
            hoveredAt = System.nanoTime();
        }
        int cw = cardW();
        int ch = cardH();
        int[] shown = shown();
        for (int n = 0; n < shown.length; n++) {
            int i = shown[n];
            int x = cardX(n);
            int y = cardY(n);
            Ui.nenkoButton(graphics, x, y, cw, ch, "", i == hovered, i == selected);
            float scale = EmotePreview.fit(cw, ch);
            float cx = x + cw / 2f;
            // postac wysrodkowana w pionie w karcie
            float feet = y + ch / 2f + scale;
            if (i == 0) {
                EmotePreview.drawCape(graphics, cx, feet, scale);
            } else {
                Emotes.Emote emote = Emotes.Emote.values()[i - 1];
                EmotePreview.draw(graphics, emote, i == hovered ? loop(hoveredAt, emote) : EmotePreview.still(emote),
                        cx, feet, scale);
            }
            if (!shop && equipped(i)) {
                graphics.fill(x + cw - 11, y + 6, x + cw - 6, y + 11, 0xFF39E58A);
            }
        }

        // duzy podglad wybranej rzeczy po prawej (obracany mysza)
        int areaTop = py() + 48;
        int areaH = btnY() - 10 - areaTop;
        float scale = EmotePreview.fit(prevW(), areaH);
        float cx = prevX() + prevW() / 2f;
        float feet = areaTop + areaH / 2f + scale;
        if (selected == 0) {
            EmotePreview.drawCape(graphics, spin, cx, feet, scale);
        } else {
            Emotes.Emote emote = Emotes.Emote.values()[selected - 1];
            EmotePreview.draw(graphics, emote, loop(openedAt, emote), spin, cx, feet, scale);
        }

        String action = shop ? "Not for sale yet" : equipped(selected) ? "Unequip" : "Equip";
        Ui.nenkoButton(graphics, prevX(), btnY(), prevW(), 30, Lang.t(action),
                !shop && !picking && Ui.inRect(mouseX, mouseY, prevX(), btnY(), prevW(), 30), false);

        if (picking) {
            graphics.fill(px(), py(), px() + pw(), py() + ph(), 0xE0000000);
            EmoteRing ring = picker();
            int over = ring.tileAt(mouseX, mouseY);
            if (over != pickHovered) {
                pickHovered = over;
                pickHoveredAt = System.nanoTime();
            }
            ring.draw(graphics, pickHovered, pickHoveredAt);
            // w srodku emotka, ktora wstawiamy
            Emotes.Emote emote = Emotes.Emote.values()[selected - 1];
            float mid = EmotePreview.fit(ring.size, ring.size);
            EmotePreview.draw(graphics, emote, loop(openedAt, emote), px() + pw() / 2f, py() + ph() / 2f + mid, mid);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double sc = FixedScale.s();
        double mx = event.x() / sc;
        double my = event.y() / sc;
        int rw = this.width;
        int rh = this.height;
        this.width = FixedScale.vw();
        this.height = FixedScale.vh();
        try {
            if (event.button() == 0 && (shop || CapeManager.ownsSelf())) {
                if (picking) {
                    int slot = picker().tileAt(mx, my);
                    if (slot >= 0) {
                        Emotes.equip(Emotes.Emote.values()[selected - 1], slot);
                        NenkoConfig.save(NenkoClient.MODULES);
                    }
                    // klikniecie obok zamyka bez zmian
                    picking = false;
                    return true;
                }
                for (int i = 0; i < ICONS.length; i++) {
                    if (Ui.inRect(mx, my, tabX(i), tabY(), 28, 24)) {
                        category = i;
                        int[] shown = shown();
                        if (java.util.Arrays.stream(shown).noneMatch(n -> n == selected)) {
                            selected = shown[0];
                            spin = 0f;
                        }
                        return true;
                    }
                }
                int card = cardAt(mx, my);
                if (card >= 0) {
                    if (card != selected) {
                        spin = 0f;
                    }
                    selected = card;
                    return true;
                }
                if (!shop && Ui.inRect(mx, my, prevX(), btnY(), prevW(), 30)) {
                    toggle(selected);
                    return true;
                }
                if (Ui.inRect(mx, my, prevX(), py() + 48, prevW(), btnY() - 10 - (py() + 48))) {
                    dragging = true;
                    lastMx = (int) mx;
                    return true;
                }
            }
        } finally {
            this.width = rw;
            this.height = rh;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void toggle(int item) {
        if (item == 0) {
            ClientSettings.capeOn = !ClientSettings.capeOn;
        } else {
            Emotes.Emote emote = Emotes.Emote.values()[item - 1];
            if (!Emotes.equipped(emote)) {
                // najpierw wybor miejsca na kole
                picking = true;
                return;
            }
            Emotes.unequip(emote);
        }
        NenkoConfig.save(NenkoClient.MODULES);
        if (item == 0) {
            NenkoNet.sendCape(ClientSettings.capeOn);
        }
    }

    @Override
    public void onClose() {
        if (picking) {
            picking = false;
            return;
        }
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
