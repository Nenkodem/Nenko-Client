package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Male pomocnicze funkcje do rysowania menu. */
final class Ui {
    static final int PURPLE = 0xFFB26BFF;

    private Ui() {
    }

    static boolean inRect(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Rysuje tekst wysrodkowany w poziomie na cx, w podanej skali. */
    static void centeredText(GuiGraphics graphics, String text, int cx, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        float width = mc.font.width(text) * scale;
        graphics.pose().pushMatrix();
        graphics.pose().translate(cx - width / 2f, (float) y);
        graphics.pose().scale(scale, scale);
        graphics.drawString(mc.font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    /** Przycisk: prostokat z wysrodkowanym tekstem. */
    static void button(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean hovered) {
        graphics.fill(x, y, x + w, y + h, hovered ? 0xFF4A3A6B : 0xFF2A2A33);
        graphics.fill(x, y, x + w, y + 1, PURPLE);
        Minecraft mc = Minecraft.getInstance();
        graphics.drawString(mc.font, label, x + (w - mc.font.width(label)) / 2, y + (h - 8) / 2, 0xFFFFFFFF);
    }

    /** Ramka o grubosci 1 piksela. */
    static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }
}
