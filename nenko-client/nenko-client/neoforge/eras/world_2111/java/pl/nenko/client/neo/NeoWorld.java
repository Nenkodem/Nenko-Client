package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.world.WorldRenderContext;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.world.WorldRenderEvents;

final class NeoWorld {
    static void register() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.AfterEntities.class, e -> {
            var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            WorldRenderContext context = new WorldRenderContext(e.getPoseStack(), buffers, e.getLevelRenderState());
            WorldRenderEvents.BEFORE_TRANSLUCENT.listeners().forEach(l -> l.render(context));
        });
    }
}
