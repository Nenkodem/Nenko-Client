package pl.nenko.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Theme;

import java.util.function.IntConsumer;

/** Male okienko z kolkiem barw (odcien/nasycenie) i suwakiem jasnosci; zwraca kolor RGB przez callback. */
public class ColorPopup {
    private static final Identifier WHEEL = Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID,
            "textures/gui/colorwheel.png");
    private static final int POP_W = 230;
    private static final int POP_H = 150;
    private static final int WHEEL_SIZE = 100;
    private static final int SLIDER_W = 92;
    private static final int SLIDER_H = 10;

    private boolean open;
    private String title = "";
    private IntConsumer onChange;
    private float hue;
    private float sat;
    private float val;
    /** Co jest przeciagane: 0 nic, 1 kolko, 2 jasnosc. */
    private int dragPart;
    private int screenW;
    private int screenH;

    public boolean isOpen() {
        return open;
    }

    public void open(String title, int rgb, IntConsumer onChange) {
        this.title = title;
        this.onChange = onChange;
        this.open = true;
        float r = ((rgb >> 16) & 0xFF) / 255f;
        float g = ((rgb >> 8) & 0xFF) / 255f;
        float b = (rgb & 0xFF) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;
        val = max;
        sat = max == 0 ? 0 : d / max;
        float h;
        if (d == 0) {
            h = 0;
        } else if (max == r) {
            h = ((g - b) / d) % 6f;
        } else if (max == g) {
            h = (b - r) / d + 2;
        } else {
            h = (r - g) / d + 4;
        }
        hue = ((h / 6f) % 1f + 1f) % 1f;
    }

    public void close() {
        open = false;
        dragPart = 0;
    }

    private int popX() {
        return (screenW - POP_W) / 2;
    }

    private int popY() {
        return (screenH - POP_H) / 2;
    }

    private int wheelX() {
        return popX() + 12;
    }

    private int wheelY() {
        return popY() + 28;
    }

    private int sliderX() {
        return popX() + 126;
    }

    private int valY() {
        return popY() + 80;
    }

    private int doneX() {
        return popX() + (POP_W - 80) / 2;
    }

    private int doneY() {
        return popY() + POP_H - 28;
    }

    private static int hsv(float h, float s, float v) {
        float c = v * s;
        float hh = (h % 1f) * 6f;
        float x = c * (1 - Math.abs(hh % 2 - 1));
        float r = 0;
        float g = 0;
        float b = 0;
        if (hh < 1) {
            r = c;
            g = x;
        } else if (hh < 2) {
            r = x;
            g = c;
        } else if (hh < 3) {
            g = c;
            b = x;
        } else if (hh < 4) {
            g = x;
            b = c;
        } else if (hh < 5) {
            r = x;
            b = c;
        } else {
            r = c;
            b = x;
        }
        float m = v - c;
        return (Math.round((r + m) * 255) << 16) | (Math.round((g + m) * 255) << 8) | Math.round((b + m) * 255);
    }

    private void apply() {
        if (onChange != null) {
            onChange.accept(hsv(hue, sat, val));
        }
    }

    private void drag(double mx, double my) {
        if (dragPart == 1) {
            double dx = mx - (wheelX() + WHEEL_SIZE / 2.0);
            double dy = my - (wheelY() + WHEEL_SIZE / 2.0);
            double r = Math.min(1.0, Math.hypot(dx, dy) / (WHEEL_SIZE / 2.0));
            hue = (float) (((Math.atan2(dy, dx) / (2 * Math.PI)) % 1.0 + 1.0) % 1.0);
            sat = (float) r;
        } else if (dragPart == 2) {
            val = (float) Math.max(0, Math.min(1, (mx - sliderX()) / SLIDER_W));
        } else {
            return;
        }
        apply();
    }

    public void render(GuiGraphics graphics, Font font, int width, int height, int mouseX, int mouseY) {
        pl.nenko.client.Compat.nextStratum(graphics);
        screenW = width;
        screenH = height;
        if (dragPart != 0) {
            drag(mouseX, mouseY);
        }
        graphics.fill(0, 0, width, height, 0x88000000);
        int x0 = popX();
        int y0 = popY();
        Ui.draw9(graphics, Ui.PANEL, x0, y0, POP_W, POP_H);
        Ui.draw9(graphics, Ui.PANEL_O, x0, y0, POP_W, POP_H);
        NenkoFont.draw(graphics, font, title, x0 + 12, y0 + 11, Theme.TEXT);

        int shade = Math.round(val * 255);
        Ui.blitTinted(graphics, WHEEL, wheelX(), wheelY(), WHEEL_SIZE, WHEEL_SIZE, 256,
                0xFF000000 | (shade << 16) | (shade << 8) | shade);
        double angle = hue * 2 * Math.PI;
        int kx = (int) Math.round(wheelX() + WHEEL_SIZE / 2.0 + Math.cos(angle) * sat * WHEEL_SIZE / 2.0);
        int ky = (int) Math.round(wheelY() + WHEEL_SIZE / 2.0 + Math.sin(angle) * sat * WHEEL_SIZE / 2.0);
        Ui.draw9Tinted(graphics, Ui.KNOB, kx - 5, ky - 5, 10, 10, 0xFF000000);
        Ui.draw9Tinted(graphics, Ui.KNOB, kx - 4, ky - 4, 8, 8, 0xFFFFFFFF);
        Ui.draw9Tinted(graphics, Ui.KNOB, kx - 3, ky - 3, 6, 6, 0xFF000000 | hsv(hue, sat, val));

        int sx = sliderX();
        graphics.fill(sx, y0 + 28, sx + SLIDER_W, y0 + 52, 0xFF000000 | hsv(hue, sat, val));
        Ui.outline(graphics, sx - 1, y0 + 27, SLIDER_W + 2, 26, Theme.TEXT);

        NenkoFont.draw(graphics, font, Lang.t("Brightness"), sx, valY() - 11, Theme.MUTED);
        int full = hsv(hue, sat, 1f);
        for (int i = 0; i < SLIDER_W; i++) {
            float t = i / (float) (SLIDER_W - 1);
            graphics.fill(sx + i, valY(), sx + i + 1, valY() + SLIDER_H, 0xFF000000 | Ui.lerpColor(0xFF000000,
                    0xFF000000 | full, t));
        }
        int knobX = sx + Math.round(val * (SLIDER_W - 1));
        Ui.draw9Tinted(graphics, Ui.KNOB, knobX - 3, valY() - 2, 6, SLIDER_H + 4, 0xFF000000);
        Ui.draw9Tinted(graphics, Ui.KNOB, knobX - 2, valY() - 1, 4, SLIDER_H + 2, 0xFFFFFFFF);

        Ui.button(graphics, doneX(), doneY(), 80, 18, Lang.tr("ui.done"),
                Ui.inRect(mouseX, mouseY, doneX(), doneY(), 80, 18));
    }

    /** Zawsze zwraca true (okienko pochlania klikniecia). */
    public boolean mouseClicked(double mx, double my) {
        if (Ui.inRect(mx, my, doneX(), doneY(), 80, 18) || !Ui.inRect(mx, my, popX(), popY(), POP_W, POP_H)) {
            close();
            return true;
        }
        double cx = wheelX() + WHEEL_SIZE / 2.0;
        double cy = wheelY() + WHEEL_SIZE / 2.0;
        if (Math.hypot(mx - cx, my - cy) <= WHEEL_SIZE / 2.0 + 3) {
            dragPart = 1;
        } else if (Ui.inRect(mx, my, sliderX() - 4, valY() - 3, SLIDER_W + 8, SLIDER_H + 6)) {
            dragPart = 2;
        }
        drag(mx, my);
        return true;
    }

    /** Zwraca true, gdy konczy przeciaganie. */
    public boolean mouseReleased() {
        if (dragPart != 0) {
            dragPart = 0;
            return true;
        }
        return false;
    }
}
