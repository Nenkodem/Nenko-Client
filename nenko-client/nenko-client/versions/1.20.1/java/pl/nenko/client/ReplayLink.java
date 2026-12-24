package pl.nenko.client;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.network.Connection;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;

/** Sztuczne polaczenie dla odtwarzacza replaya: pakiety odczytujemy i obslugujemy recznie. */
final class ReplayLink {
    private ReplayLink() {
    }

    static EmbeddedChannel open(Minecraft mc, Connection c, GameProfile profile) {
        // to, co klient wysyla, trafia do bufora kanalu i jest tam wyrzucane przez odtwarzacz
        return new EmbeddedChannel(c);
    }

    static void listen(Minecraft mc, Connection c, GameProfile profile) {
        c.setProtocol(ConnectionProtocol.PLAY);
        c.setListener(new net.minecraft.client.multiplayer.ClientPacketListener(mc,
                new net.minecraft.client.gui.screens.TitleScreen(), c, null, profile,
                mc.getTelemetryManager().createWorldSessionManager(false, java.time.Duration.ZERO, null)));
    }

    @SuppressWarnings("unchecked")
    static void feed(Connection c, EmbeddedChannel channel, char phase, byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int id = buf.readVarInt();
        Packet<?> packet = ConnectionProtocol.PLAY.createPacket(PacketFlow.CLIENTBOUND, id, buf);
        ((Packet<PacketListener>) packet).handle(c.getPacketListener());
    }
}
