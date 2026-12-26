package pl.nenko.client.neo.fabric.api.client.rendering.v1;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.neo.Event;

/** Stare API HUD (do 1.21.5): drugi argument to DeltaTracker albo float, mod go nie uzywa. */
public interface HudRenderCallback {
    Event<HudRenderCallback> EVENT = new Event<>();

    void onHudRender(GuiGraphics graphics, Object delta);
}
