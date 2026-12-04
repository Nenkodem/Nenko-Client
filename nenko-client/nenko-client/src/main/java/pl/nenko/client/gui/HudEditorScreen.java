package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.HudWidget;

import java.util.List;

/**
 * Edytor HUD: kliknij element, zeby go wybrac, i przeciagnij w dowolne miejsce.
 * Wybrany element ma w rogach uchwyty - przeciagnij rog, zeby plynnie zmienic jego rozmiar
 * (przeciwlegly rog stoi w miejscu, tak jak przy zmianie rozmiaru zdjecia).
 * Backspace albo X wylacza wybrany element (jego miejsce i rozmiar zostaja zapamietane). Esc zamyka edytor.
 */
public class HudEditorScreen extends Screen {
    /** Rozmiar uchwytu w rogu i promien, w jakim mozna go zlapac. */
    private static final int HANDLE = 8;
    private static final int GRAB = 7;
    private static final int CLOSE = 12;
    private static final int DONE_W = 100;
    private static final int DONE_H = 20;

    private HudWidget selected;
    private HudWidget dragging;
    private int grabDx;
    private int grabDy;
    /** Zmiana rozmiaru: ktory rog jest ciagniety (0 = lewy gorny, 1 = prawy gorny, 2 = lewy dolny, 3 = prawy dolny). */
    private HudWidget resizing;
    private int corner;
    private int anchorX;
    private int anchorY;

    public HudEditorScreen() {
        super(Component.literal("HUD editor"));
    }

    private String selectedLabel() {
        if (selected == null) {
            return "";
        }
        return selected.getName() + "  " + String.format(java.util.Locale.ROOT, "%.2f", selected.getScale()) + "x";
    }

    /** Pozycja rogu elementu: 0 = lewy gorny, 1 = prawy gorny, 2 = lewy dolny, 3 = prawy dolny. */
    /** Przycisk X wybranego elementu: tuz nad jego prawym gornym rogiem (zawsze na ekranie). */
    private int closeX() {
        return Math.min(selected.getX() + selected.scaledWidth() - CLOSE, this.width - CLOSE - 1);
    }

    private int closeY() {
        return Math.max(1, selected.getY() - CLOSE - 6);
    }

    /** Wylacza wybrany element; pozycja i skala zostaja w configu, wiec po ponownym wlaczeniu wroci na swoje miejsce. */
    private void disableSelected() {
        selected.setEnabled(false);
        selected = null;
        dragging = null;
        resizing = null;
        NenkoConfig.save(NenkoClient.MODULES);
    }

    private static int cornerX(HudWidget w, int c) {
        return (c & 1) == 0 ? w.getX() : w.getX() + w.scaledWidth();
    }

    private static int cornerY(HudWidget w, int c) {
        return (c & 2) == 0 ? w.getY() : w.getY() + w.scaledHeight();
    }

    /** Ktory rog wybranego elementu jest pod kursorem (-1 = zaden). */
    private int cornerAt(double mx, double my) {
        if (selected == null) {
            return -1;
        }
        for (int c = 0; c < 4; c++) {
            if (Math.abs(mx - cornerX(selected, c)) <= GRAB && Math.abs(my - cornerY(selected, c)) <= GRAB) {
                return c;
            }
        }
        return -1;
    }

    /** Plynna zmiana rozmiaru: skala wynika z odleglosci kursora od przeciwleglego rogu. */
    private void resizeTo(int mouseX, int mouseY) {
        float sx = Math.abs(mouseX - anchorX) / (float) resizing.getWidth();
        float sy = Math.abs(mouseY - anchorY) / (float) resizing.getHeight();
        resizing.setScale((sx + sy) / 2f);
        int x = (corner & 1) == 0 ? anchorX - resizing.scaledWidth() : anchorX;
        int y = (corner & 2) == 0 ? anchorY - resizing.scaledHeight() : anchorY;
        resizing.setPosition(x, y);
    }

    private int doneX() {
        return (this.width - DONE_W) / 2;
    }

    private int doneY() {
        return this.height - DONE_H - 10;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x55000000);

        // zmiana rozmiaru albo przeciaganie wybranego elementu
        if (resizing != null) {
            resizeTo(mouseX, mouseY);
        } else if (dragging != null) {
            dragging.setPosition(mouseX - grabDx, mouseY - grabDy);
        }

        // elementy HUD z ramkami (w edytorze widac wszystkie wlaczone, takze TNT bez wybuchu)
        for (HudWidget widget : NenkoClient.MODULES.getWidgets()) {
            if (!widget.isEnabled()) {
                continue;
            }
            widget.draw(graphics);
            boolean hot = widget == selected || widget == dragging
                    || (dragging == null && widget.contains(mouseX, mouseY));
            Ui.outline(graphics, widget.getX(), widget.getY(), widget.scaledWidth(), widget.scaledHeight(),
                    widget == selected ? Theme.ACCENT : (hot ? Theme.ACCENT_SOFT : 0x66FFFFFF));
        }

        // uchwyty w rogach wybranego elementu
        if (selected != null && selected.isEnabled()) {
            for (int c = 0; c < 4; c++) {
                Ui.draw9(graphics, Ui.KNOB, cornerX(selected, c) - HANDLE / 2, cornerY(selected, c) - HANDLE / 2,
                        HANDLE, HANDLE);
            }
        }

        // przycisk X nad wybranym elementem
        if (selected != null) {
            boolean over = Ui.inRect(mouseX, mouseY, closeX(), closeY(), CLOSE, CLOSE);
            Ui.draw9(graphics, over ? Ui.BTN_HOVER : Ui.BTN, closeX(), closeY(), CLOSE, CLOSE);
            Ui.draw9(graphics, over ? Ui.BTN_O_HOVER : Ui.BTN_O, closeX(), closeY(), CLOSE, CLOSE);
            Ui.centeredText(graphics, "x", closeX() + CLOSE / 2, closeY() + (CLOSE - 8) / 2, 1.0f, Theme.TEXT);
        }

        // pasek na gorze: nazwa i skala wybranego elementu
        if (selected != null) {
            Ui.centeredText(graphics, selectedLabel(), this.width / 2, 12, 1.0f, Theme.TEXT);
        } else {
            Ui.centeredText(graphics, "Click an element to select it", this.width / 2, 12, 1.0f, Theme.TEXT);
        }
        Ui.centeredText(graphics, "Drag to move  -  drag a corner to resize  -  Backspace or the X button to turn off", this.width / 2, 34, 1.0f, Theme.MUTED);

        Ui.button(graphics, doneX(), doneY(), DONE_W, DONE_H, "Done",
                Ui.inRect(mouseX, mouseY, doneX(), doneY(), DONE_W, DONE_H));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        double mx = event.x();
        double my = event.y();

        // przycisk X: wylacza wybrany element
        if (selected != null && Ui.inRect(mx, my, closeX(), closeY(), CLOSE, CLOSE)) {
            disableSelected();
            return true;
        }

        // uchwyt w rogu wybranego elementu: zaczynamy zmiane rozmiaru
        int grabbed = cornerAt(mx, my);
        if (grabbed >= 0) {
            resizing = selected;
            corner = grabbed;
            anchorX = cornerX(selected, 3 - grabbed);
            anchorY = cornerY(selected, 3 - grabbed);
            return true;
        }

        // Done: wracamy do menu
        if (Ui.inRect(mx, my, doneX(), doneY(), DONE_W, DONE_H)) {
            NenkoConfig.save(NenkoClient.MODULES);
            Minecraft.getInstance().setScreen(new ClickGuiScreen());
            return true;
        }

        // zlap element (od gory: ostatnio narysowany ma pierwszenstwo)
        List<HudWidget> widgets = NenkoClient.MODULES.getWidgets();
        for (int i = widgets.size() - 1; i >= 0; i--) {
            HudWidget widget = widgets.get(i);
            if (widget.isEnabled() && widget.contains(mx, my)) {
                selected = widget;
                dragging = widget;
                grabDx = (int) (mx - widget.getX());
                grabDy = (int) (my - widget.getY());
                return true;
            }
        }

        // klik w puste miejsce odznacza
        selected = null;
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int code = event.key();
        if (selected != null && (code == GLFW.GLFW_KEY_BACKSPACE || code == GLFW.GLFW_KEY_DELETE)) {
            disableSelected();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (resizing != null || dragging != null) {
            resizing = null;
            dragging = null;
            NenkoConfig.save(NenkoClient.MODULES);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
