package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.CapeManager;
import pl.nenko.client.Compat;
import pl.nenko.client.SkinLibrary;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Emotes;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.NenkoNet;
import pl.nenko.client.Theme;

import java.nio.file.Path;
import java.util.List;

/**
 * Garderoba: kosmetyki, zmiana skina i sklep. W kosmetykach i sklepie po lewej sa rzeczy pokazane na skinie
 * gracza, po prawej duzy podglad. Sklep widza na razie tylko wlasciciele i niczego jeszcze nie sprzedaje.
 */
public class WardrobeScreen extends Screen {
    private static final int PAD = 16;
    private static final int COLS = 5;
    private static final int GAP = 8;
    private static final int COSMETICS = 0;
    private static final int SKIN = 1;
    private static final int SHOP = 2;

    private int section = COSMETICS;
    private List<SkinLibrary.Skin> skins = List.of();
    private long skinsAt;
    private SkinLibrary.Skin chosen;
    private boolean chosenSlim;
    private int skinPage;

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
    private static final String[] ICONS = {"tab_all", "tab_capes", "tab_emotes"};
    private static final int CAT_W = 36;
    private static final int CAT_H = 30;
    private int hovered = -1;
    private long hoveredAt;
    private final long openedAt = System.nanoTime();

    private final Screen parent;

    public WardrobeScreen(Screen parent) {
        super(Component.literal("Wardrobe"));
        this.parent = parent;
        SkinLibrary.status = null;
        SkinLibrary.saveCurrent();
    }

    private boolean shop() {
        return section == SHOP;
    }

    private int sections() {
        return CapeManager.ownsSelf() ? 3 : 2;
    }

    /** Lewy pasek z zakladkami Kosmetyki / Skin / Sklep. */
    private int sideW() {
        return Math.min(128, pw() / 5);
    }

    private int sectionX() {
        return px() + 8;
    }

    private int sectionY(int i) {
        return py() + 48 + i * 38;
    }

    private int sectionW() {
        return sideW() - 16;
    }

    private int gridX() {
        return px() + sideW() + PAD;
    }

    private int pw() {
        return Math.min(this.width - 40, 980);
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
        return Math.min(260, pw() * 30 / 100);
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
        return (prevX() - PAD - gridX() - (COLS - 1) * GAP) / COLS;
    }

    /** Tyle rzedow kart naraz; reszte przewija sie kolkiem. */
    private static final int ROWS = 3;
    private int scrollRow;

    private int cardH() {
        int rows = ROWS;
        return Math.min((ph() - 48 - PAD - (rows - 1) * GAP) / rows, cardW() * 3 / 2);
    }

    private int cardX(int i) {
        return gridX() + (i % COLS) * (cardW() + GAP);
    }

    private int cardY(int i) {
        return py() + 48 + (i / COLS) * (cardH() + GAP);
    }

    /** Rzeczy widoczne w wybranej kategorii. */
    private int[] shown() {
        int from = category == 2 ? 1 : 0;
        int to = category == 1 ? 1 : items();
        scrollRow = Math.max(0, Math.min(scrollRow, (to - from + COLS - 1) / COLS - ROWS));
        int[] out = new int[Math.min(ROWS * COLS, to - from - scrollRow * COLS)];
        for (int i = 0; i < out.length; i++) {
            out[i] = from + scrollRow * COLS + i;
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
        return (gridX() + prevX() - PAD) / 2 - (3 * CAT_W + 2 * 6) / 2 + i * (CAT_W + 6);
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
        graphics.fill(px() + sideW(), py() + 10, px() + sideW() + 1, py() + ph() - 10, Theme.c(0x3339E58A));
        String title = Lang.t("Wardrobe");
        Ui.text(graphics, title, px() + 10, py() + 16,
                Math.min(1.4f, (sideW() - 18) / (float) Math.max(1, NenkoFont.width(this.font, title))), Theme.TEXT);
        String[] names = {"Cosmetics", "Skin", "Shop"};
        for (int i = 0; i < sections(); i++) {
            Ui.nenkoButton(graphics, sectionX(), sectionY(i), sectionW(), 30, Lang.t(names[i]),
                    !picking && Ui.inRect(mouseX, mouseY, sectionX(), sectionY(i), sectionW(), 30), i == section);
        }
        if (section == SKIN) {
            renderSkins(graphics, mouseX, mouseY);
            return;
        }
        if (!shop() && !CapeManager.ownsSelf()) {
            NenkoFont.draw(graphics, this.font, Lang.t("You don't have any cosmetics yet."), px() + PAD, py() + 54,
                    Theme.MUTED);
            return;
        }
        for (int i = 0; i < ICONS.length; i++) {
            Ui.nenkoButton(graphics, tabX(i), tabY(), CAT_W, CAT_H, "",
                    !picking && Ui.inRect(mouseX, mouseY, tabX(i), tabY(), CAT_W, CAT_H), i == category);
            Icons.drawUi(graphics, ICONS[i], tabX(i) + (CAT_W - 20) / 2, tabY() + (CAT_H - 20) / 2, 20,
                    i == category ? Theme.c(0xFF39E58A) : Theme.c(0xFFDDE5E0));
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
            if (!shop() && equipped(i)) {
                graphics.fill(x + cw - 11, y + 6, x + cw - 6, y + 11, Theme.c(0xFF39E58A));
            }
        }

        // pasek przewijania, gdy wiecej niz mieści się na ekranie
        int total = category == 1 ? 1 : category == 2 ? items() - 1 : items();
        int rows = (total + COLS - 1) / COLS;
        if (rows > ROWS) {
            int track = ROWS * (ch + GAP) - GAP;
            int bar = prevX() - PAD / 2 - 2;
            graphics.fill(bar, py() + 48, bar + 3, py() + 48 + track, Theme.c(0x3339E58A));
            graphics.fill(bar, py() + 48 + track * scrollRow / rows, bar + 3,
                    py() + 48 + track * (scrollRow + ROWS) / rows, Theme.c(0xFF39E58A));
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

        String action = shop() ? "Not for sale yet" : equipped(selected) ? "Unequip" : "Equip";
        Ui.nenkoButton(graphics, prevX(), btnY(), prevW(), 30, Lang.t(action),
                !shop() && !picking && Ui.inRect(mouseX, mouseY, prevX(), btnY(), prevW(), 30), false);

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
            for (int i = 0; event.button() == 0 && !picking && i < sections(); i++) {
                if (Ui.inRect(mx, my, sectionX(), sectionY(i), sectionW(), 30)) {
                    section = i;
                    dragging = false;
                    spin = 0f;
                    return true;
                }
            }
            if (event.button() == 0 && section == SKIN) {
                if (clickSkins(mx, my)) {
                    return true;
                }
            } else if (event.button() == 0 && (shop() || CapeManager.ownsSelf())) {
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
                    if (Ui.inRect(mx, my, tabX(i), tabY(), CAT_W, CAT_H)) {
                        category = i;
                        scrollRow = 0;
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
                if (!shop() && Ui.inRect(mx, my, prevX(), btnY(), prevW(), 30)) {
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

    // ---------- zmiana skina ----------

    private int perPage() {
        return COLS * 2;
    }

    private int skinCardH() {
        return Math.min((ph() - 48 - PAD - 40 - GAP) / 2, cardW() * 3 / 2);
    }

    private int skinCardY(int n) {
        return py() + 48 + (n / COLS) * (skinCardH() + GAP);
    }

    private int bottomY() {
        return py() + ph() - PAD - 24;
    }

    private int pages() {
        return Math.max(1, (skins.size() + perPage() - 1) / perPage());
    }

    private void renderSkins(GuiGraphics graphics, int mouseX, int mouseY) {
        if (System.nanoTime() - skinsAt > 1_000_000_000L) {
            skinsAt = System.nanoTime();
            skins = SkinLibrary.list();
        }
        skinPage = Math.min(skinPage, pages() - 1);
        int cw = cardW();
        int ch = skinCardH();
        for (int n = 0; n < perPage() && skinPage * perPage() + n < skins.size(); n++) {
            SkinLibrary.Skin skin = skins.get(skinPage * perPage() + n);
            int x = cardX(n);
            int y = skinCardY(n);
            Ui.nenkoButton(graphics, x, y, cw, ch, "", Ui.inRect(mouseX, mouseY, x, y, cw, ch),
                    chosen != null && chosen.file().equals(skin.file()));
            float scale = EmotePreview.fit(cw, ch);
            EmotePreview.drawSkin(graphics, skin.texture(), skin.slim(), 0f, x + cw / 2f, y + ch / 2f + scale, scale);
        }
        int left = gridX();
        int width = prevX() - PAD - left;
        if (skins.isEmpty()) {
            fitText(graphics, Lang.t("Drop a skin PNG file onto this window"), left + width / 2, py() + 90, width,
                    Theme.MUTED);
        }
        Ui.nenkoButton(graphics, left, bottomY(), 120, 24, Lang.t("Open folder"),
                Ui.inRect(mouseX, mouseY, left, bottomY(), 120, 24), false);
        if (pages() > 1) {
            Ui.nenkoButton(graphics, left + width - 40, bottomY(), 40, 24, (skinPage + 1) + "/" + pages(),
                    Ui.inRect(mouseX, mouseY, left + width - 40, bottomY(), 40, 24), false);
        }

        int areaTop = py() + 48;
        int areaH = btnY() - 74 - areaTop;
        float scale = EmotePreview.fit(prevW(), areaH);
        float cx = prevX() + prevW() / 2f;
        float feet = areaTop + areaH / 2f + scale;
        if (chosen != null) {
            EmotePreview.drawSkin(graphics, chosen.texture(), chosenSlim, spin, cx, feet, scale);
            Ui.nenkoButton(graphics, prevX(), btnY() - 36, prevW(), 30,
                    Lang.t(chosenSlim ? "Arms: slim" : "Arms: classic"),
                    Ui.inRect(mouseX, mouseY, prevX(), btnY() - 36, prevW(), 30), false);
            Ui.nenkoButton(graphics, prevX(), btnY(), prevW(), 30, Lang.t("Use this skin"),
                    !SkinLibrary.busy && Ui.inRect(mouseX, mouseY, prevX(), btnY(), prevW(), 30), false);
        } else {
            // bez wyboru: obecny skin
            EmotePreview.drawStanding(graphics, spin, cx, feet, scale);
        }
        String status = SkinLibrary.status;
        if (status != null) {
            fitText(graphics, Lang.t(status), (int) cx, btnY() - 56, prevW(), Theme.TEXT);
        }
    }

    private void fitText(GuiGraphics graphics, String text, int cx, int y, int width, int color) {
        Ui.centeredText(graphics, text, cx, y, Math.min(1f, width / (float) Math.max(1, NenkoFont.width(this.font, text))),
                color);
    }

    private boolean clickSkins(double mx, double my) {
        for (int n = 0; n < perPage() && skinPage * perPage() + n < skins.size(); n++) {
            if (Ui.inRect(mx, my, cardX(n), skinCardY(n), cardW(), skinCardH())) {
                chosen = skins.get(skinPage * perPage() + n);
                chosenSlim = chosen.slim();
                spin = 0f;
                SkinLibrary.status = null;
                return true;
            }
        }
        int left = gridX();
        int width = prevX() - PAD - left;
        if (Ui.inRect(mx, my, left, bottomY(), 120, 24)) {
            Compat.openFolder(SkinLibrary.folder());
            return true;
        }
        if (pages() > 1 && Ui.inRect(mx, my, left + width - 40, bottomY(), 40, 24)) {
            skinPage = (skinPage + 1) % pages();
            return true;
        }
        if (chosen != null && Ui.inRect(mx, my, prevX(), btnY() - 36, prevW(), 30)) {
            chosenSlim = !chosenSlim;
            return true;
        }
        if (chosen != null && Ui.inRect(mx, my, prevX(), btnY(), prevW(), 30)) {
            SkinLibrary.Skin skin = chosen;
            boolean slim = chosenSlim;
            SkinLibrary.upload(skin, slim);
            return true;
        }
        if (Ui.inRect(mx, my, prevX(), py() + 48, prevW(), btnY() - 74 - (py() + 48))) {
            dragging = true;
            lastMx = (int) mx;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (section != SKIN && !picking && scrollY != 0) {
            // zakres przycinany w shown()
            scrollRow -= (int) Math.signum(scrollY);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (SkinLibrary.add(files)) {
            section = SKIN;
            picking = false;
            skinsAt = 0L;
            SkinLibrary.status = null;
        } else {
            section = SKIN;
            picking = false;
            SkinLibrary.status = "This is not a 64x64 skin";
        }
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
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
