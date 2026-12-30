package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Compat;
import pl.nenko.client.Theme;
import pl.nenko.client.module.impl.CrosshairModule;

/** Edytor celownika: rysowanie na siatce 15x15 (lewy przycisk maluje, prawy kasuje), paleta, symetria. */
public class CrosshairEditorScreen extends Screen {
    private static final int N = CrosshairModule.N;
    private static final int CELL = 14;
    private static final int SW = 20;
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFB0B0B0, 0xFF505050, 0xFF000000,
            0xFFFF3B3B, 0xFFFF8A00, 0xFFFFE600, 0xFF2ECC71,
            0xFF00D8FF, 0xFF3B7BFF, 0xFFA855F7, 0xFFFF4DFF};

    private final Screen previous;
    private int color = PALETTE[0];
    private boolean mirrorX = true;
    private boolean mirrorY = true;
    /** 0 = nie maluje, 1 = maluje kolorem, 2 = kasuje. */
    private int paintMode;

    public CrosshairEditorScreen(Screen previous) {
        super(Component.literal("Crosshair"));
        this.previous = previous;
    }

    private int panelW() {
        return N * CELL + 32 + 4 * (SW + 4) + 32;
    }

    private int panelH() {
        return N * CELL + 64;
    }

    private int px() {
        return (this.width - panelW()) / 2;
    }

    private int py() {
        return (this.height - panelH()) / 2;
    }

    private int gx() {
        return px() + 16;
    }

    private int gy() {
        return py() + 40;
    }

    private int sideX() {
        return gx() + N * CELL + 16;
    }

    private int swX(int i) {
        return sideX() + (i % 4) * (SW + 4);
    }

    private int swY(int i) {
        return gy() + (i / 4) * (SW + 4);
    }

    private int buttonY(int i) {
        return gy() + 3 * (SW + 4) + 12 + i * 24;
    }

    private int buttonW() {
        return 4 * (SW + 4) - 4;
    }

    /** Przyciski 0 i 1 (odbicia) stoja obok siebie w pierwszym rzedzie, reszta pod nimi. */
    private int btnX(int i) {
        return i < 2 ? sideX() + i * (btnW(i) + 4) : sideX();
    }

    private int btnW(int i) {
        return i < 2 ? (buttonW() - 4) / 2 : buttonW();
    }

    private int btnY(int i) {
        return buttonY(i < 2 ? 0 : i - 1);
    }

    /** Ikona odbicia: dwa trojkaty zwrocone do siebie i przerywana os (poziome = os pionowa, pionowe = os ppozioma). */
    private static void mirrorIcon(GuiGraphics g, int x, int y, int w, int h, boolean vertical, boolean on) {
        int color = on ? Theme.ACCENT : 0xFFCCCCCC;
        int cx = x + w / 2;
        int cy = y + h / 2;
        for (int d = 0; d < 5; d++) {
            int half = 4 - d;
            if (!vertical) {
                g.fill(cx - 7 + d, cy - half, cx - 6 + d, cy + half + 1, color);
                g.fill(cx + 7 - d, cy - half, cx + 8 - d, cy + half + 1, color);
            } else {
                g.fill(cx - half, cy - 7 + d, cx + half + 1, cy - 6 + d, color);
                g.fill(cx - half, cy + 7 - d, cx + half + 1, cy + 8 - d, color);
            }
        }
        for (int k = -5; k <= 5; k += 2) {
            if (!vertical) {
                g.fill(cx, cy + k, cx + 1, cy + k + 1, color);
            } else {
                g.fill(cx + k, cy, cx + k + 1, cy + 1, color);
            }
        }
    }

    private void paintAt(int cellX, int cellY, int argb) {
        CrosshairModule m = CrosshairModule.get();
        m.set(cellX, cellY, argb);
        if (mirrorX) {
            m.set(N - 1 - cellX, cellY, argb);
        }
        if (mirrorY) {
            m.set(cellX, N - 1 - cellY, argb);
        }
        if (mirrorX && mirrorY) {
            m.set(N - 1 - cellX, N - 1 - cellY, argb);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        CrosshairModule m = CrosshairModule.get();
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), panelW(), panelH());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), panelW(), panelH());
        Ui.text(graphics, "Crosshair editor", px() + 16, py() + 14, 1.3f, Theme.TEXT);

        // malowanie przytrzymanym przyciskiem (odczyt stanu myszy, zeby dzialalo tak samo na kazdej wersji)
        if (paintMode != 0) {
            long window = Compat.windowHandle(Minecraft.getInstance().getWindow());
            int button = paintMode == 1 ? GLFW.GLFW_MOUSE_BUTTON_LEFT : GLFW.GLFW_MOUSE_BUTTON_RIGHT;
            if (GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS) {
                int cx = (mouseX - gx()) / CELL;
                int cy = (mouseY - gy()) / CELL;
                if (mouseX >= gx() && mouseY >= gy() && cx >= 0 && cx < N && cy >= 0 && cy < N) {
                    paintAt(cx, cy, paintMode == 1 ? color : 0);
                }
            } else {
                paintMode = 0;
                m.save();
            }
        }

        // siatka: ciemne tlo z szachownica, komorki, linie srodkowe
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                int bg = ((x + y) & 1) == 0 ? 0xFF2A2A2A : 0xFF333333;
                graphics.fill(gx() + x * CELL, gy() + y * CELL, gx() + (x + 1) * CELL, gy() + (y + 1) * CELL, bg);
                int c = m.get(x, y);
                if (c != 0) {
                    graphics.fill(gx() + x * CELL + 1, gy() + y * CELL + 1, gx() + (x + 1) * CELL - 1,
                            gy() + (y + 1) * CELL - 1, c);
                }
            }
        }
        int mid = N / 2;
        Ui.outline(graphics, gx() + mid * CELL, gy() + mid * CELL, CELL, CELL, 0x66FFFFFF);
        Ui.outline(graphics, gx() - 1, gy() - 1, N * CELL + 2, N * CELL + 2, Theme.MUTED);

        // paleta
        for (int i = 0; i < PALETTE.length; i++) {
            graphics.fill(swX(i), swY(i), swX(i) + SW, swY(i) + SW, PALETTE[i]);
            Ui.outline(graphics, swX(i) - 1, swY(i) - 1, SW + 2, SW + 2,
                    PALETTE[i] == color ? Theme.ACCENT : 0x55FFFFFF);
        }

        // przyciski
        String[] labels = {"", "", "Clear", "Reset", "Done"};
        for (int i = 0; i < labels.length; i++) {
            Ui.button(graphics, btnX(i), btnY(i), btnW(i), 20, labels[i],
                    Ui.inRect(mouseX, mouseY, btnX(i), btnY(i), btnW(i), 20));
        }
        mirrorIcon(graphics, btnX(0), btnY(0), btnW(0), 20, false, mirrorX);
        mirrorIcon(graphics, btnX(1), btnY(1), btnW(1), 20, true, mirrorY);
        NenkoFont.draw(graphics, this.font, "Left click: paint   Right click: erase", gx(), gy() + N * CELL + 8,
                Theme.MUTED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        int button = event.button();
        if (mx >= gx() && my >= gy() && mx < gx() + N * CELL && my < gy() + N * CELL && (button == 0 || button == 1)) {
            paintMode = button == 0 ? 1 : 2;
            return true;
        }
        if (button != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        for (int i = 0; i < PALETTE.length; i++) {
            if (Ui.inRect(mx, my, swX(i), swY(i), SW, SW)) {
                color = PALETTE[i];
                return true;
            }
        }
        CrosshairModule m = CrosshairModule.get();
        for (int i = 0; i < 5; i++) {
            if (Ui.inRect(mx, my, btnX(i), btnY(i), btnW(i), 20)) {
                switch (i) {
                    case 0 -> mirrorX = !mirrorX;
                    case 1 -> mirrorY = !mirrorY;
                    case 2 -> {
                        m.clearGrid();
                        m.save();
                    }
                    case 3 -> {
                        m.resetGrid();
                        m.save();
                    }
                    default -> onClose();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void onClose() {
        CrosshairModule.get().save();
        Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public boolean isPauseScreen() {
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
