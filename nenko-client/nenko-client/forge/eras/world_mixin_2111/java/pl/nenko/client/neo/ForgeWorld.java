package pl.nenko.client.neo;

import com.mojang.blaze3d.vertex.PoseStack;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.world.WorldRenderContext;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.LevelRenderState;

/** Rysowanie w swiecie (waypointy, obrysy): ten Forge nie ma juz zdarzenia, wola nas mixin. */
public final class ForgeWorld {
    static void register() {
    }

    public static void render(PoseStack pose, LevelRenderState state) {
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        WorldRenderContext context = new WorldRenderContext(pose, buffers, state);
        WorldRenderEvents.BEFORE_TRANSLUCENT.listeners().forEach(l -> l.render(context));
        buffers.endBatch();
    }
}
