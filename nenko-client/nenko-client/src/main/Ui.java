package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.Theme;

/** Male pomocnicze funkcje do rysowania menu (czcionka zostaje ta z Minecrafta). */
final class Ui {
    private Ui() {
    }

    static boolean inRect(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Rysuje tekst od lewej strony x, w podanej skali. */
    static void text(GuiGraphics graphics, String text, int x, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) x, (float) y);
        graphics.pose().scale(scale, scale);
        graphics.drawString(mc.font, text, 0, 0, color);
        graphics.pose().popMatrix();
    }

    /** Rysuje tekst wysrodkowany w poziomie na cx, w podanej skali. */
    static void centeredText(GuiGraphics graphics, String text, int cx, int y, float scale, int color) {
        Minecraft mc = Minecraft.getInstance();
        float width = mc.font.width(text) * scale;
        text(graphics, text, Math.round(cx - width / 2f), y, scale, color);
    }

    /** Przycisk: prostokat z wysrodkowanym tekstem. */
    static void button(GuiGraphics graphics, int x, int y, int w, int h, String label, boolean hovered) {
        graphics.fill(x, y, x + w, y + h, hovered ? Theme.ACCENT_DARK : Theme.PANEL_LIGHT);
        graphics.fill(x, y, x + w, y + 1, Theme.ACCENT);
        Minecraft mc = Minecraft.getInstance();
        graphics.drawString(mc.font, label, x + (w - mc.font.width(label)) / 2, y + (h - 8) / 2, Theme.TEXT);
    }

    /** Ramka o grubosci 1 piksela. */
    static void outline(GuiGraphics graphics, int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + 1, color);
        graphics.fill(x, y + h - 1, x + w, y + h, color);
        graphics.fill(x, y, x + 1, y + h, color);
        graphics.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Mieszanie dwoch kolorow ARGB (t = 0..1). */
    static int lerpColor(int from, int to, float t) {
        int a = (int) (((from >>> 24) & 0xFF) * (1 - t) + ((to >>> 24) & 0xFF) * t);
        int r = (int) (((from >>> 16) & 0xFF) * (1 - t) + ((to >>> 16) & 0xFF) * t);
        int g = (int) (((from >>> 8) & 0xFF) * (1 - t) + ((to >>> 8) & 0xFF) * t);
        int b = (int) ((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** Pionowy gradient na caly prostokat (rysowany paskami). */
    static void gradient(GuiGraphics graphics, int x, int y, int w, int h, int top, int bottom) {
        int bands = 48;
        for (int i = 0; i < bands; i++) {
            int y0 = y + i * h / bands;
            int y1 = y + (i + 1) * h / bands;
            graphics.fill(x, y0, x + w, y1, lerpColor(top, bottom, i / (bands - 1f)));
        }
    }
}
