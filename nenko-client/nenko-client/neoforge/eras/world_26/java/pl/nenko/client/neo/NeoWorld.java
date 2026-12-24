package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.level.LevelRenderEvents;

final class NeoWorld {
    static void register() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.AfterTranslucentBlocks.class, e -> {
            var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
            var context = new LevelRenderEvents.Context(e.getPoseStack(), buffers, null);
            LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.listeners().forEach(l -> l.render(context));
            buffers.endBatch();
        });
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class, e -> {
            var context = new LevelRenderEvents.Context(e.getPoseStack(), null, e.getSubmitNodeCollector());
            LevelRenderEvents.COLLECT_SUBMITS.listeners().forEach(l -> l.render(context));
        });
    }
}
