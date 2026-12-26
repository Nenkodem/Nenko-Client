package pl.nenko.client.neo;

import net.minecraftforge.client.event.ScreenEvent;
import pl.nenko.client.neo.fabric.api.client.screen.v1.ScreenEvents;

final class ForgeScreenRender {
    static void register() {
        ScreenEvent.Render.Post.BUS.addListener(e -> {
            ScreenEvents.fireRender(e.getScreen(), e.getGuiGraphics(), e.getMouseX(), e.getMouseY(), e.getPartialTick());
        });
    }
}
