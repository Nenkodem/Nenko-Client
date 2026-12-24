package pl.nenko.client.neo.fabric.api.client.networking.v1;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import pl.nenko.client.neo.Event;

public final class ClientPlayConnectionEvents {
    public interface Join {
        void onJoin(ClientPacketListener handler, Object sender, Minecraft client);
    }

    public interface Disconnect {
        void onDisconnect(ClientPacketListener handler, Minecraft client);
    }

    public static final Event<Join> JOIN = new Event<>();
    public static final Event<Disconnect> DISCONNECT = new Event<>();
}
