package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.WorldRenderEvents;

final class NeoWorld {
    static void register() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, e -> {
            if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            var context = new WorldRenderEvents.Context(e.getPoseStack(), mc.renderBuffers().bufferSource(), e.getCamera());
            WorldRenderEvents.AFTER_TRANSLUCENT.listeners().forEach(l -> l.render(context));
            mc.renderBuffers().bufferSource().endBatch();
        });
    }
}
