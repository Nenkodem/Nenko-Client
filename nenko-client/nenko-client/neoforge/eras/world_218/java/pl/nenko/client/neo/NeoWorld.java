package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.WorldRenderEvents;

final class NeoWorld {
    static void register() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.AfterTranslucentBlocks.class, e -> {
            Minecraft mc = Minecraft.getInstance();
            var context = new WorldRenderEvents.Context(e.getPoseStack(), mc.renderBuffers().bufferSource(),
                    mc.gameRenderer.getMainCamera());
            WorldRenderEvents.AFTER_TRANSLUCENT.listeners().forEach(l -> l.render(context));
            mc.renderBuffers().bufferSource().endBatch();
        });
    }
}
