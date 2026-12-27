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
 * Kosmetyki: po lewej lista posiadanych rzeczy (same miniatury), po prawej duzy podglad wybranej peleryny,
 * a pod nim przycisk Zaloz / Zdejmij.
 */
public class CosmeticsScreen extends Screen {
    private static final Identifier CAPE = Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko.png");
    private static final int PAD = 16;
    private static final int LIST_W = 120;
    private static final int CARD_W = 120;
    private static final int CARD_H = 140;
    private static final int EMOTES_H = 22 + 3 * 24;

    private final Screen parent;

    public CosmeticsScreen(Screen parent) {
        super(Component.literal("Cosmetics"));
        this.parent = parent;
    }

    private int pw() {
        return Math.min(this.width - 60, 760);
    }

    private int ph() {
        return Math.min(this.height - 60, 440);
    }

    private int px() {
        return (this.width - pw()) / 2;
    }

    private int py() {
        return (this.height - ph()) / 2;
    }

    private int listX() {
        return px() + PAD;
    }

    private int listY() {
        return py() + 48;
    }

    private static final int PREV_W = 210;

    private int prevX() {
        return px() + pw() - PAD - PREV_W;
    }

    private int prevW() {
        return PREV_W;
    }

    private int btnW() {
        return prevW();
    }

    private int btnX() {
        return prevX() + (prevW() - btnW()) / 2;
    }

    /** Karta peleryny kurczy sie, gdy pod nia nie mieszcza sie przyciski emotek. */
    private int cardH() {
        return Math.max(60, Math.min(CARD_H, ph() - 48 - PAD - EMOTES_H));
    }

    private int emoteY(int i) {
        return listY() + cardH() + 22 + i * 24;
    }

    private int btnY() {
        return py() + ph() - PAD - 34;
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
        // lista (na razie jedna rzecz): sama miniatura peleryny, bez nazwy
        int lx = listX();
        int ly = listY();
        Ui.nenkoButton(graphics, lx, ly, CARD_W, cardH(), "", false, true);
        int thumbH = cardH() - 12;
        graphics.blit(RenderPipelines.GUI_TEXTURED, CAPE, lx + (CARD_W - thumbH * 10 / 16) / 2, ly + 6, 16f, 16f,
                thumbH * 10 / 16, thumbH, 160, 256, 1024, 512);

        // emotki (w swiecie: zamykaja okno i pokazuja Cie z przodu)
        boolean inWorld = Minecraft.getInstance().player != null;
        NenkoFont.draw(graphics, this.font, Lang.t("Emotes"), lx + 2, emoteY(0) - 12, Theme.MUTED);
        for (int i = 0; i < Emotes.Emote.values().length; i++) {
            Ui.nenkoButton(graphics, lx, emoteY(i), CARD_W, 20, Lang.t(Emotes.Emote.values()[i].label),
                    inWorld && Ui.inRect(mouseX, mouseY, lx, emoteY(i), CARD_W, 20), false);
        }

        // podglad skina (obracany myszka) po prawej
        int areaTop = py() + 48;
        int areaH = btnY() - 10 - areaTop;
        if (SkinPreview.available()) {
            SkinPreview.draw(graphics, prevX(), areaTop, prevW(), areaH);
        } else {
            int capeH = Math.max(40, Math.min(areaH, 240));
            int capeW = capeH * 10 / 16;
            graphics.blit(RenderPipelines.GUI_TEXTURED, CAPE, prevX() + (prevW() - capeW) / 2,
                    areaTop + (areaH - capeH) / 2, 16f, 16f, capeW, capeH, 160, 256, 1024, 512);
        }

        Ui.nenkoButton(graphics, btnX(), btnY(), btnW(), 30,
                ClientSettings.capeOn ? Lang.t("Unequip") : Lang.t("Equip"),
                Ui.inRect(mouseX, mouseY, btnX(), btnY(), btnW(), 30), false);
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
                for (int i = 0; i < Emotes.Emote.values().length; i++) {
                    if (Minecraft.getInstance().player != null && Ui.inRect(mx, my, listX(), emoteY(i), CARD_W, 20)) {
                        Emotes.play(Emotes.Emote.values()[i]);
                        Minecraft.getInstance().setScreen(null);
                        return true;
                    }
                }
                if (Ui.inRect(mx, my, btnX(), btnY(), btnW(), 30)) {
                    ClientSettings.capeOn = !ClientSettings.capeOn;
                    NenkoConfig.save(NenkoClient.MODULES);
                    NenkoNet.sendCape(ClientSettings.capeOn);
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

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
