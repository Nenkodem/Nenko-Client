package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
 * po prawej duzy podglad wybranej i przycisk Zaloz / Zdejmij.
 */
public class CosmeticsScreen extends Screen {
    private static final int PAD = 16;
    private static final int COLS = 5;
    private static final int GAP = 8;

    /** Wybrana rzecz: 0 = peleryna, dalej emotki w kolejnosci z Emotes.Emote. */
    private int selected;
    private int hovered = -1;
    private long hoveredAt;
    private final long openedAt = System.nanoTime();

    private final Screen parent;

    public CosmeticsScreen(Screen parent) {
        super(Component.literal("Cosmetics"));
        this.parent = parent;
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

    private int cardAt(double mx, double my) {
        for (int i = 0; i < items(); i++) {
            if (Ui.inRect(mx, my, cardX(i), cardY(i), cardW(), cardH())) {
                return i;
            }
        }
        return -1;
    }

    private static boolean equipped(int item) {
        return item == 0 ? ClientSettings.capeOn
                : !ClientSettings.emotesOff.contains(Emotes.Emote.values()[item - 1].name());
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
                SkinPreview.rotate((mouseX - lastMx) * 1.5f);
                lastMx = mouseX;
            } else {
                dragging = false;
            }
        }
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), pw(), ph());
        Ui.text(graphics, Lang.t("Cosmetics"), px() + PAD, py() + 14, 1.6f, Theme.TEXT);
        if (!CapeManager.ownsSelf()) {
            NenkoFont.draw(graphics, this.font, Lang.t("You don't have any cosmetics yet."), px() + PAD, py() + 54,
                    Theme.MUTED);
            return;
        }
        int now = cardAt(mouseX, mouseY);
        if (now != hovered) {
            hovered = now;
            hoveredAt = System.nanoTime();
        }
        int cw = cardW();
        int ch = cardH();
        for (int i = 0; i < items(); i++) {
            int x = cardX(i);
            int y = cardY(i);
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
            if (equipped(i)) {
                graphics.fill(x + cw - 11, y + 6, x + cw - 6, y + 11, 0xFF39E58A);
            }
        }

        // duzy podglad wybranej rzeczy po prawej
        int areaTop = py() + 48;
        int areaH = btnY() - 10 - areaTop;
        if (selected == 0) {
            if (SkinPreview.available()) {
                SkinPreview.draw(graphics, prevX(), areaTop, prevW(), areaH);
            } else {
                float scale = EmotePreview.fit(prevW(), areaH);
                EmotePreview.drawCape(graphics, prevX() + prevW() / 2f, areaTop + areaH / 2f + scale, scale);
            }
        } else {
            Emotes.Emote emote = Emotes.Emote.values()[selected - 1];
            float scale = EmotePreview.fit(prevW(), areaH);
            EmotePreview.draw(graphics, emote, loop(openedAt, emote), prevX() + prevW() / 2f,
                    areaTop + areaH / 2f + scale, scale);
        }

        Ui.nenkoButton(graphics, prevX(), btnY(), prevW(), 30,
                equipped(selected) ? Lang.t("Unequip") : Lang.t("Equip"),
                Ui.inRect(mouseX, mouseY, prevX(), btnY(), prevW(), 30), false);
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
            if (event.button() == 0 && CapeManager.ownsSelf()) {
                int card = cardAt(mx, my);
                if (card >= 0) {
                    selected = card;
                    return true;
                }
                if (Ui.inRect(mx, my, prevX(), btnY(), prevW(), 30)) {
                    toggle(selected);
                    return true;
                }
                if (selected == 0 && Ui.inRect(mx, my, prevX(), py() + 48, prevW(), btnY() - 10 - (py() + 48))) {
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

    private static void toggle(int item) {
        if (item == 0) {
            ClientSettings.capeOn = !ClientSettings.capeOn;
        } else {
            String name = Emotes.Emote.values()[item - 1].name();
            if (!ClientSettings.emotesOff.remove(name)) {
                ClientSettings.emotesOff.add(name);
            }
        }
        NenkoConfig.save(NenkoClient.MODULES);
        if (item == 0) {
            NenkoNet.sendCape(ClientSettings.capeOn);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
