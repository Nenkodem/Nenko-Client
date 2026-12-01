package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.module.Module;

import java.util.List;

/**
 * Menu Nenko Client (Right Shift): duze kafelki.
 * Na gorze nazwa, pod nia ikona, na samym dole przelacznik. Klik w kafelek = wlacz/wylacz.
 */
public class ClickGuiScreen extends Screen {
    private static final int TILE_W = 88;
    private static final int TILE_H = 92;
    private static final int GAP = 6;
    private static final int HEADER = 36;
    private static final int BUTTON_W = 130;
    private static final int BUTTON_H = 20;

    public ClickGuiScreen() {
        super(Component.literal("Nenko Client"));
    }

    private List<Module> modules() {
        return NenkoClient.MODULES.getModules();
    }

    private int cols() {
        int fit = (this.width - 16 + GAP) / (TILE_W + GAP);
        return Math.max(1, Math.min(Math.min(4, modules().size()), fit));
    }

    private int rows() {
        int cols = cols();
        return (modules().size() + cols - 1) / cols;
    }

    private int top() {
        int total = HEADER + rows() * (TILE_H + GAP) + BUTTON_H;
        return Math.max(4, (this.height - total) / 2);
    }

    private int gridLeft() {
        int cols = cols();
        return (this.width - (cols * TILE_W + (cols - 1) * GAP)) / 2;
    }

    private int tileX(int index) {
        return gridLeft() + (index % cols()) * (TILE_W + GAP);
    }

    private int tileY(int index) {
        return top() + HEADER + (index / cols()) * (TILE_H + GAP);
    }

    private int buttonX() {
        return (this.width - BUTTON_W) / 2;
    }

    private int buttonY() {
        return top() + HEADER + rows() * (TILE_H + GAP) + 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);

        Ui.centeredText(graphics, "Nenko Client", this.width / 2, top(), 2.0f, Ui.PURPLE);
        Ui.centeredText(graphics, "Kliknij kafelek, aby wlaczyc lub wylaczyc", this.width / 2, top() + 22, 1.0f, 0xFFAAAAAA);

        List<Module> list = modules();
        for (int i = 0; i < list.size(); i++) {
            drawTile(graphics, list.get(i), tileX(i), tileY(i), mouseX, mouseY);
        }

        boolean overButton = Ui.inRect(mouseX, mouseY, buttonX(), buttonY(), BUTTON_W, BUTTON_H);
        Ui.button(graphics, buttonX(), buttonY(), BUTTON_W, BUTTON_H, "Edytuj HUD (przeciaganie)", overButton);
    }

    private void drawTile(GuiGraphics graphics, Module module, int x, int y, int mouseX, int mouseY) {
        boolean hovered = Ui.inRect(mouseX, mouseY, x, y, TILE_W, TILE_H);
        boolean on = module.isEnabled();

        graphics.fill(x, y, x + TILE_W, y + TILE_H, hovered ? 0xEE2E2E3A : 0xEE1B1B22);
        graphics.fill(x, y, x + TILE_W, y + 3, on ? Ui.PURPLE : 0xFF444450);

        // nazwa na gorze
        Ui.centeredText(graphics, module.getName(), x + TILE_W / 2, y + 9, 1.2f, 0xFFFFFFFF);

        // ikona pod nazwa (przedmiot z Minecrafta, powiekszony 2x)
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) (x + (TILE_W - 32) / 2), (float) (y + 26));
        graphics.pose().scale(2.0f, 2.0f);
        graphics.renderItem(module.getIcon(), 0, 0);
        graphics.pose().popMatrix();

        // przelacznik na samym dole
        int tw = 40;
        int th = 16;
        int tx = x + (TILE_W - tw) / 2;
        int ty = y + TILE_H - th - 10;
        graphics.fill(tx, ty, tx + tw, ty + th, on ? 0xFF3BA55C : 0xFF555560);
        int knobX = on ? tx + tw - th + 2 : tx + 2;
        graphics.fill(knobX, ty + 2, knobX + th - 4, ty + th - 2, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            List<Module> list = modules();
            for (int i = 0; i < list.size(); i++) {
                if (Ui.inRect(event.x(), event.y(), tileX(i), tileY(i), TILE_W, TILE_H)) {
                    list.get(i).toggle();
                    NenkoConfig.save(NenkoClient.MODULES);
                    return true;
                }
            }
            if (Ui.inRect(event.x(), event.y(), buttonX(), buttonY(), BUTTON_W, BUTTON_H)) {
                Minecraft.getInstance().setScreen(new HudEditorScreen());
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
