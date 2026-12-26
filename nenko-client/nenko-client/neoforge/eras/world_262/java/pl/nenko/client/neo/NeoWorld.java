package pl.nenko.client.neo;

import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.level.LevelRenderEvents;

final class NeoWorld {
    static void register() {
        NeoForge.EVENT_BUS.addListener(SubmitCustomGeometryEvent.class, e -> {
            var context = new LevelRenderEvents.Context(e.getPoseStack(), e.getSubmitNodeCollector());
            LevelRenderEvents.COLLECT_SUBMITS.listeners().forEach(l -> l.render(context));
        });
    }
}
