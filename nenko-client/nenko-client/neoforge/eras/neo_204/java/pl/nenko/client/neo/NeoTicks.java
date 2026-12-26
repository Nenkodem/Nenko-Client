package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TickEvent;
import pl.nenko.client.neo.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

final class NeoTicks {
    static void register() {
        NeoForge.EVENT_BUS.addListener(TickEvent.ClientTickEvent.class, e -> {
            var event = e.phase == TickEvent.Phase.START ? ClientTickEvents.START_CLIENT_TICK : ClientTickEvents.END_CLIENT_TICK;
            event.listeners().forEach(l -> l.tick(Minecraft.getInstance()));
        });
    }
}
