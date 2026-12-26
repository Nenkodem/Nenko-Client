package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.WorldRenderEvents;

final class ForgeWorld {
    static void register() {
        MinecraftForge.EVENT_BUS.addListener((RenderLevelStageEvent e) -> {
            if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            // do 1.20.4 obrot kamery jest w macierzy zdarzenia (nie w macierzy widoku), trzeba jej uzyc
            var context = new WorldRenderEvents.Context(e.getPoseStack(), mc.renderBuffers().bufferSource(), e.getCamera());
            WorldRenderEvents.AFTER_TRANSLUCENT.listeners().forEach(l -> l.render(context));
            mc.renderBuffers().bufferSource().endBatch();
        });
    }
}
