package pl.nenko.client.neo;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.WorldRenderEvents;

/** Rysowanie w swiecie (waypointy, obrysy): ten Forge nie ma juz zdarzenia, wola nas mixin. */
public final class ForgeWorld {
    static void register() {
    }

    public static void render(PoseStack pose, MultiBufferSource.BufferSource buffers, Camera camera) {
        var context = new WorldRenderEvents.Context(pose, buffers, camera);
        WorldRenderEvents.AFTER_TRANSLUCENT.listeners().forEach(l -> l.render(context));
        buffers.endBatch();
    }
}
