package pl.nenko.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.PanoramaRenderer;
import net.minecraft.network.chat.Component;

/** 1.20 - 1.20.1: Screen.render nie rysuje zadnego tla, wiec robimy to sami. */
public abstract class NenkoBackdropScreen extends Screen {
    private final PanoramaRenderer panorama = new PanoramaRenderer(TitleScreen.CUBE_MAP);

    protected NenkoBackdropScreen(Component title) {
        super(title);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        if (this.minecraft.level == null) {
            panorama.render(delta, 1f);
        } else {
            renderBackground(g);
        }
        super.render(g, mouseX, mouseY, delta);
    }
}
