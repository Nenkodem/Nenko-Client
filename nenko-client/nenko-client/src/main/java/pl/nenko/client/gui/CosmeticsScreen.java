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

/** Kosmetyki: lista posiadanych rzeczy, ktore mozna zalozyc albo zdjac (na razie peleryna Nenko). */
public class CosmeticsScreen extends Screen {
    private static final Identifier CAPE = Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko.png");
    private static final int W = 300;
    private static final int H = 150;
    private static final int PAD = 14;

    private final Screen parent;

    public CosmeticsScreen(Screen parent) {
        super(Component.literal("Cosmetics"));
        this.parent = parent;
    }

    private int px() {
        return (this.width - W) / 2;
    }

    private int py() {
        return (this.height - H) / 2;
    }

    private int btnX() {
        return px() + W - PAD - 90;
    }

    private int btnY() {
        return py() + 50;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), W, H);
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), W, H);
        Ui.text(graphics, Lang.t("Cosmetics"), px() + PAD, py() + 12, 2.0f, Theme.TEXT);
        if (!CapeManager.ownsSelf()) {
            graphics.drawString(this.font, Lang.t("You don't have any cosmetics yet."), px() + PAD, py() + 50, Theme.MUTED);
            return;
        }
        int x = px() + PAD;
        int y = py() + 42;
        graphics.blit(RenderPipelines.GUI_TEXTURED, CAPE, x, y, 16f, 16f, 40, 64, 160, 256, 1024, 512);
        graphics.drawString(this.font, Lang.t("Nenko Cape"), x + 52, y + 4, Theme.TEXT);
        graphics.drawString(this.font, ClientSettings.capeOn ? Lang.t("Equipped") : Lang.t("Not equipped"),
                x + 52, y + 18, ClientSettings.capeOn ? Theme.ACCENT : Theme.MUTED);
        Ui.button(graphics, btnX(), btnY(), 90, 20, ClientSettings.capeOn ? Lang.t("Unequip") : Lang.t("Equip"),
                Ui.inRect(mouseX, mouseY, btnX(), btnY(), 90, 20));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && CapeManager.ownsSelf()
                && Ui.inRect(event.x(), event.y(), btnX(), btnY(), 90, 20)) {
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
