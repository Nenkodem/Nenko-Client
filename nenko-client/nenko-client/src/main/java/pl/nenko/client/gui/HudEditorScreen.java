package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;
import pl.nenko.client.module.HudWidget;

import java.util.List;

/**
 * Edytor HUD: kliknij element, zeby go wybrac, i przeciagnij w dowolne miejsce.
 * Na gorze mozna zmienic skale wybranego elementu (kazdy ma wlasna). Esc zamyka edytor.
 */
public class HudEditorScreen extends Screen {
    private static final int BTN_W = 18;
    private static final int BTN_H = 20;
    private static final int DONE_W = 120;
    private static final int DONE_H = 20;

    private HudWidget selected;
    private HudWidget dragging;
    private int grabDx;
    private int grabDy;

    public HudEditorScreen() {
        super(Component.literal("Edytor HUD"));
    }

    private String selectedLabel() {
        if (selected == null) {
            return "";
        }
        return selected.getName() + "  -  skala " + selected.getScale() + "x";
    }

    private int labelWidth() {
        return Minecraft.getInstance().font.width(selectedLabel());
    }

    private int minusX() {
        return this.width / 2 - labelWidth() / 2 - BTN_W - 6;
    }

    private int plusX() {
        return this.width / 2 + labelWidth() / 2 + 6;
    }

    private int doneX() {
        return (this.width - DONE_W) / 2;
    }

    private int doneY() {
        return this.height - DONE_H - 10;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        // przeciaganie wybranego elementu
        if (dragging != null) {
            dragging.setPosition(mouseX - grabDx, mouseY - grabDy);
        }

        // elementy HUD z ramkami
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

        // pasek na gorze: skala wybranego elementu
        if (selected != null) {
            Ui.centeredText(graphics, selectedLabel(), this.width / 2, 12, 1.0f, Theme.TEXT);
            Ui.button(graphics, minusX(), 6, BTN_W, BTN_H, "-", Ui.inRect(mouseX, mouseY, minusX(), 6, BTN_W, BTN_H));
            Ui.button(graphics, plusX(), 6, BTN_W, BTN_H, "+", Ui.inRect(mouseX, mouseY, plusX(), 6, BTN_W, BTN_H));
        } else {
            Ui.centeredText(graphics, "Kliknij element, aby go wybrać", this.width / 2, 12, 1.0f, Theme.TEXT);
        }
        Ui.centeredText(graphics, "Przeciągnij element myszką. Wyłączone elementy włączysz w menu.",
                this.width / 2, 34, 1.0f, Theme.MUTED);

        Ui.button(graphics, doneX(), doneY(), DONE_W, DONE_H, "Gotowe",
                Ui.inRect(mouseX, mouseY, doneX(), doneY(), DONE_W, DONE_H));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }
        double mx = event.x();
        double my = event.y();

        // przyciski skali wybranego elementu
        if (selected != null) {
            if (Ui.inRect(mx, my, minusX(), 6, BTN_W, BTN_H)) {
                selected.setScale(selected.getScale() - 0.25f);
                NenkoConfig.save(NenkoClient.MODULES);
                return true;
            }
            if (Ui.inRect(mx, my, plusX(), 6, BTN_W, BTN_H)) {
                selected.setScale(selected.getScale() + 0.25f);
                NenkoConfig.save(NenkoClient.MODULES);
                return true;
            }
        }

        // Gotowe: wracamy do menu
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
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != null) {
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
