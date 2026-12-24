package pl.nenko.client.neo.fabric.api.client.networking.v1;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import pl.nenko.client.neo.Event;

public final class ClientLoginConnectionEvents {
    public interface Init {
        void onInit(ClientHandshakePacketListenerImpl handler, Minecraft client);
    }

    public static final Event<Init> INIT = new Event<>();
}
