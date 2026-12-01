package pl.nenko.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.module.Module;

import java.util.List;

/** Menu Nenko Client (Right Shift): klik w modul = wlacz/wylacz. */
public class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 160;
    private static final int HEADER_HEIGHT = 18;
    private static final int ROW_HEIGHT = 16;

    public ClickGuiScreen() {
        super(Component.literal("Nenko Client"));
    }

    private int panelX() {
        return (this.width - PANEL_WIDTH) / 2;
    }

    private int panelY() {
        List<Module> modules = NenkoClient.MODULES.getModules();
        int total = HEADER_HEIGHT + modules.size() * ROW_HEIGHT;
        return (this.height - total) / 2;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        List<Module> modules = NenkoClient.MODULES.getModules();
        int x = panelX();
        int y = panelY();
        int total = HEADER_HEIGHT + modules.size() * ROW_HEIGHT;

        graphics.fill(0, 0, this.width, this.height, 0x66000000);
        graphics.fill(x, y, x + PANEL_WIDTH, y + total, 0xDD111111);
        graphics.fill(x, y, x + PANEL_WIDTH, y + HEADER_HEIGHT, 0xFFB26BFF);
        graphics.drawString(this.font, "Nenko Client", x + 6, y + 5, 0xFFFFFFFF);

        int rowY = y + HEADER_HEIGHT;
        for (Module module : modules) {
            boolean hovered = mouseX >= x && mouseX < x + PANEL_WIDTH
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            if (hovered) {
                graphics.fill(x, rowY, x + PANEL_WIDTH, rowY + ROW_HEIGHT, 0x33FFFFFF);
            }
            int color = module.isEnabled() ? 0xFF55FF55 : 0xFFFF5555;
            graphics.drawString(this.font, module.getName(), x + 6, rowY + 4, 0xFFFFFFFF);
            String state = module.isEnabled() ? "ON" : "OFF";
            graphics.drawString(this.font, state, x + PANEL_WIDTH - 6 - this.font.width(state), rowY + 4, color);
            rowY += ROW_HEIGHT;
        }

        // opis modulu pod kursorem
        rowY = y + HEADER_HEIGHT;
        for (Module module : modules) {
            if (mouseX >= x && mouseX < x + PANEL_WIDTH && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT) {
                graphics.drawString(this.font, module.getDescription(), x, y + total + 6, 0xFFAAAAAA);
            }
            rowY += ROW_HEIGHT;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int x = panelX();
            int rowY = panelY() + HEADER_HEIGHT;
            for (Module module : NenkoClient.MODULES.getModules()) {
                if (event.x() >= x && event.x() < x + PANEL_WIDTH
                        && event.y() >= rowY && event.y() < rowY + ROW_HEIGHT) {
                    module.toggle();
                    return true;
                }
                rowY += ROW_HEIGHT;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
