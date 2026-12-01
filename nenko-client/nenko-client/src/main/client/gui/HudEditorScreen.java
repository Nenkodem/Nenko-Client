package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.module.HudWidget;

import java.util.List;

/**
 * Edytor HUD: przeciagnij kazdy wlaczony element myszka w dowolne miejsce ekranu.
 * Na gorze mozna zmienic skale calego HUD. Esc zamyka edytor.
 * Mysz jest obslugiwana w render(), zeby nie zalezec od zmian w sygnaturach metod Screen.
 */
public class HudEditorScreen extends Screen {
    private HudWidget dragging;
    private int grabDx;
    private int grabDy;
    private boolean wasDown;

    public HudEditorScreen() {
        super(Component.literal("Edytor HUD"));
        // zeby klikniecie, ktore otworzylo ten ekran, nie zlapalo elementu
        this.wasDown = Minecraft.getInstance().mouseHandler.isLeftPressed();
    }

    private int scaleMinusX() {
        return this.width / 2 - 70;
    }

    private int scalePlusX() {
        return this.width / 2 + 54;
    }

    private int doneX() {
        return (this.width - 120) / 2;
    }

    private int doneY() {
        return this.height - 30;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        List<HudWidget> widgets = NenkoClient.MODULES.getWidgets();

        // obsluga myszy (kliknij i przeciagnij)
        boolean down = Minecraft.getInstance().mouseHandler.isLeftPressed();
        if (down && !wasDown) {
            onPress(mouseX, mouseY, widgets);
        } else if (down && dragging != null) {
            dragging.setPosition(mouseX - grabDx, mouseY - grabDy);
        } else if (!down && wasDown) {
            if (dragging != null) {
                dragging = null;
                NenkoConfig.save(NenkoClient.MODULES);
            }
        }
        wasDown = down;

        // elementy HUD z ramkami
        for (HudWidget widget : widgets) {
            if (!widget.isEnabled()) {
                continue;
            }
            widget.draw(graphics);
            boolean hot = widget == dragging || (dragging == null && widget.contains(mouseX, mouseY));
            Ui.outline(graphics, widget.getX(), widget.getY(), widget.scaledWidth(), widget.scaledHeight(),
                    hot ? Ui.PURPLE : 0x88FFFFFF);
        }

        // pasek skali na gorze
        Ui.centeredText(graphics, "Skala HUD: " + NenkoConfig.scale + "x", this.width / 2, 12, 1.0f, 0xFFFFFFFF);
        Ui.button(graphics, scaleMinusX(), 6, 16, 20, "-", Ui.inRect(mouseX, mouseY, scaleMinusX(), 6, 16, 20));
        Ui.button(graphics, scalePlusX(), 6, 16, 20, "+", Ui.inRect(mouseX, mouseY, scalePlusX(), 6, 16, 20));
        Ui.centeredText(graphics, "Przeciagnij elementy myszka. Wylaczone elementy wlaczysz w menu.",
                this.width / 2, 32, 1.0f, 0xFFAAAAAA);

        Ui.button(graphics, doneX(), doneY(), 120, 20, "Gotowe", Ui.inRect(mouseX, mouseY, doneX(), doneY(), 120, 20));
    }

    private void onPress(int mouseX, int mouseY, List<HudWidget> widgets) {
        if (Ui.inRect(mouseX, mouseY, scaleMinusX(), 6, 16, 20)) {
            NenkoConfig.setScale(NenkoConfig.scale - 0.25f);
            NenkoConfig.save(NenkoClient.MODULES);
            return;
        }
        if (Ui.inRect(mouseX, mouseY, scalePlusX(), 6, 16, 20)) {
            NenkoConfig.setScale(NenkoConfig.scale + 0.25f);
            NenkoConfig.save(NenkoClient.MODULES);
            return;
        }
        if (Ui.inRect(mouseX, mouseY, doneX(), doneY(), 120, 20)) {
            NenkoConfig.save(NenkoClient.MODULES);
            Minecraft.getInstance().setScreen(new ClickGuiScreen());
            return;
        }
        // zlap element (od gory: ostatnio narysowany ma pierwszenstwo)
        for (int i = widgets.size() - 1; i >= 0; i--) {
            HudWidget widget = widgets.get(i);
            if (widget.isEnabled() && widget.contains(mouseX, mouseY)) {
                dragging = widget;
                grabDx = mouseX - widget.getX();
                grabDy = mouseY - widget.getY();
                return;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
