package pl.nenko.client.neo.fabric.api.client.event.lifecycle.v1;

import net.minecraft.client.Minecraft;
import pl.nenko.client.neo.Event;

public final class ClientTickEvents {
    public interface Tick {
        void tick(Minecraft client);
    }

    public static final Event<Tick> START_CLIENT_TICK = new Event<>();
    public static final Event<Tick> END_CLIENT_TICK = new Event<>();
}
