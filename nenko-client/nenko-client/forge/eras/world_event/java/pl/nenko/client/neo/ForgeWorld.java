package pl.nenko.client.neo;

import com.mojang.blaze3d.vertex.PoseStack;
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
            // obrot kamery jest juz w macierzy widoku, rysujemy wzgledem pozycji kamery
            var context = new WorldRenderEvents.Context(new PoseStack(), mc.renderBuffers().bufferSource(), e.getCamera());
            WorldRenderEvents.AFTER_TRANSLUCENT.listeners().forEach(l -> l.render(context));
            mc.renderBuffers().bufferSource().endBatch();
        });
    }
}
