package pl.nenko.client.neo;

import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import pl.nenko.client.neo.fabric.api.client.screen.v1.ScreenEvents;

final class ForgeScreenRender {
    static void register() {
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Render.Post e) -> {
            ScreenEvents.fireRender(e.getScreen(), e.getGuiGraphics(), e.getMouseX(), e.getMouseY(), e.getPartialTick());
        });
    }
}
