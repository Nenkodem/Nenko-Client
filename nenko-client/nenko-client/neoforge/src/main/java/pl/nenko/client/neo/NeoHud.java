package pl.nenko.client.neo;

import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.HudRenderCallback;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.hud.HudElementRegistry;

final class NeoHud {
    static void register() {
        NeoForge.EVENT_BUS.addListener(RenderGuiLayerEvent.Pre.class, e -> {
            for (HudElementRegistry.Attached a : HudElementRegistry.ELEMENTS) {
                if (a.before().equals(e.getName())) {
                    a.element().render(e.getGuiGraphics(), e.getPartialTick());
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Post.class, e -> HudElementRegistry.LAST
                .forEach(h -> h.render(e.getGuiGraphics(), e.getPartialTick())));
        NeoForge.EVENT_BUS.addListener(RenderGuiEvent.Post.class, e -> HudRenderCallback.EVENT.listeners()
                .forEach(l -> l.onHudRender(e.getGuiGraphics(), e.getPartialTick())));
    }
}
