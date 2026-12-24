package pl.nenko.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.network.chat.Component;

/** 1.20.2 - 1.20.4: poza swiatem gra rysowalaby ziemie, wiec rysujemy panorame. */
public abstract class NenkoBackdropScreen extends Screen {
    private final PanoramaRenderer panorama = new PanoramaRenderer(TitleScreen.CUBE_MAP);

    protected NenkoBackdropScreen(Component title) {
        super(title);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) {
            panorama.render(delta, 1f);
        } else {
            super.renderBackground(g, mouseX, mouseY, delta);
        }
    }
}
