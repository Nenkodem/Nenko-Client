package pl.nenko.client.neo;

import com.mojang.blaze3d.vertex.PoseStack;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.renderer.SubmitNodeCollector;

/** Rysowanie w swiecie (waypointy, obrysy): ten Forge nie ma juz zdarzenia, wola nas mixin. */
public final class ForgeWorld {
    static void register() {
    }

    public static void render(PoseStack pose, SubmitNodeCollector collector) {
        var context = new LevelRenderEvents.Context(pose, collector);
        LevelRenderEvents.COLLECT_SUBMITS.listeners().forEach(l -> l.render(context));
    }
}
