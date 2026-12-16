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
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.NenkoNet;
import pl.nenko.client.Theme;

/**
 * Kosmetyki: po lewej lista posiadanych rzeczy, po prawej duzy podglad wybranej (peleryna i elytra),
 * a pod nim przycisk Zaloz / Zdejmij.
 */
public class CosmeticsScreen extends Screen {
    private static final Identifier CAPE = Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko.png");
    private static final Identifier ELYTRA = Identifier.fromNamespaceAndPath("nenkoclient",
            "textures/cape/nenko_elytra.png");
    private static final int PAD = 16;
    private static final int LIST_W = 170;
    private static final int CARD_H = 44;

    private final Screen parent;

    public CosmeticsScreen(Screen parent) {
        super(Component.literal("Cosmetics"));
        this.parent = parent;
    }

    private int pw() {
        return Math.min(this.width - 40, 560);
    }

    private int ph() {
        return Math.min(this.height - 40, 340);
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

    private int prevX() {
        return px() + PAD + LIST_W + PAD;
    }

    private int prevW() {
        return px() + pw() - PAD - prevX();
    }

    private int btnW() {
        return Math.min(200, prevW());
    }

    private int btnX() {
        return prevX() + (prevW() - btnW()) / 2;
    }

    private int btnY() {
        return py() + ph() - PAD - 30;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), pw(), ph());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), pw(), ph());
        Ui.text(graphics, Lang.t("Cosmetics"), px() + PAD, py() + 14, 1.6f, Theme.TEXT);
        if (!CapeManager.ownsSelf()) {
            NenkoFont.draw(graphics, this.font, Lang.t("You don't have any cosmetics yet."), px() + PAD, py() + 54,
                    Theme.MUTED);
            return;
        }
        // lista (na razie jedna rzecz)
        int lx = listX();
        int ly = listY();
        Ui.nenkoButton(graphics, lx, ly, LIST_W, CARD_H, "", false, true);
        NenkoFont.draw(graphics, this.font, Lang.t("Nenko Cape"), lx + 12, ly + 10, Theme.TEXT);
        NenkoFont.draw(graphics, this.font, ClientSettings.capeOn ? Lang.t("Equipped") : Lang.t("Not equipped"),
                lx + 12, ly + 26, ClientSettings.capeOn ? Theme.ACCENT : Theme.MUTED);

        // duzy podglad: peleryna (tyl) i elytra
        int areaTop = py() + 48;
        int areaH = btnY() - 14 - areaTop;
        int capeH = Math.max(40, Math.min(areaH, 220));
        int capeW = capeH * 10 / 16;
        int elW = Math.min(prevW() - capeW - 36, capeH * 12 / 11);
        int elH = elW * 11 / 12;
        int totalW = capeW + 28 + elW;
        int cx = prevX() + (prevW() - totalW) / 2;
        int cy = areaTop + (areaH - capeH) / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, CAPE, cx, cy, 16f, 16f, capeW, capeH, 160, 256, 1024, 512);
        graphics.blit(RenderPipelines.GUI_TEXTURED, ELYTRA, cx + capeW + 28, cy + (capeH - elH) / 2, 352f, 0f, elW, elH,
                384, 352, 1024, 512);

        Ui.nenkoButton(graphics, btnX(), btnY(), btnW(), 30,
                ClientSettings.capeOn ? Lang.t("Unequip") : Lang.t("Equip"),
                Ui.inRect(mouseX, mouseY, btnX(), btnY(), btnW(), 30), false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && CapeManager.ownsSelf()
                && Ui.inRect(event.x(), event.y(), btnX(), btnY(), btnW(), 30)) {
            ClientSettings.capeOn = !ClientSettings.capeOn;
            NenkoConfig.save(NenkoClient.MODULES);
            NenkoNet.sendCape(ClientSettings.capeOn);
            return true;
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
