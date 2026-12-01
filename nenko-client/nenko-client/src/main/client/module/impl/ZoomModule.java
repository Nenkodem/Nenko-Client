package pl.nenko.client.module.impl;

import net.minecraft.world.item.Items;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.module.Module;

/** Przytrzymaj klawisz (domyslnie C), zeby przyblizyc obraz. */
public class ZoomModule extends Module {
    private static final int ZOOM_FOV = 30;

    private boolean zooming;
    private int savedFov;

    public ZoomModule() {
        super("zoom", "Zoom", Items.SPYGLASS, true);
    }

    @Override
    public void onTick() {
        boolean wantZoom = NenkoClient.ZOOM_KEY.isDown() && mc.screen == null;
        if (wantZoom && !zooming) {
            savedFov = mc.options.fov().get();
            zooming = true;
        }
        if (wantZoom) {
            mc.options.fov().set(ZOOM_FOV);
        } else if (zooming) {
            mc.options.fov().set(savedFov);
            zooming = false;
        }
    }

    @Override
    public void onDisable() {
        if (zooming) {
            mc.options.fov().set(savedFov);
            zooming = false;
        }
    }
}
