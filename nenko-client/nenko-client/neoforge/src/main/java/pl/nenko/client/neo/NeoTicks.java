package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import pl.nenko.client.neo.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

final class NeoTicks {
    static void register() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class,
                e -> ClientTickEvents.START_CLIENT_TICK.listeners().forEach(l -> l.tick(Minecraft.getInstance())));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class,
                e -> ClientTickEvents.END_CLIENT_TICK.listeners().forEach(l -> l.tick(Minecraft.getInstance())));
    }
}
