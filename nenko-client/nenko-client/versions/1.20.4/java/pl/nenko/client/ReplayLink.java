package pl.nenko.client;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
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
    private static Channel channel;

    private ReplayLink() {
    }

    static EmbeddedChannel open(Minecraft mc, Connection c, GameProfile profile) {
        // to, co klient wysyla, trafia do bufora kanalu i jest tam wyrzucane przez odtwarzacz
        EmbeddedChannel created = new EmbeddedChannel(c);
        channel = created;
        return created;
    }

    /** Od 1.20.2 kanal pamieta aktualny protokol; normalnie ustawia go dekoder, ktory tu omijamy. */
    private static void protocol(Channel channel, ConnectionProtocol protocol) {
        channel.attr(Connection.ATTRIBUTE_CLIENTBOUND_PROTOCOL).set(protocol.codec(PacketFlow.CLIENTBOUND));
        channel.attr(Connection.ATTRIBUTE_SERVERBOUND_PROTOCOL).set(protocol.codec(PacketFlow.SERVERBOUND));
    }

    static void listen(Minecraft mc, Connection c, GameProfile profile) {
        protocol(channel, ConnectionProtocol.CONFIGURATION);
        c.setListener(new net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl(mc, c,
                Compat.cookie(mc, profile)));
    }

    @SuppressWarnings("unchecked")
    static void feed(Connection c, EmbeddedChannel embedded, char phase, byte[] data) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
        int id = buf.readVarInt();
        ConnectionProtocol protocol = phase == 'C' ? ConnectionProtocol.CONFIGURATION : ConnectionProtocol.PLAY;
        Packet<?> packet = protocol.codec(PacketFlow.CLIENTBOUND).createPacket(id, buf);
        // pakiet konczacy etap (np. koniec konfiguracji) przelacza protokol, zanim zostanie obsluzony
        ConnectionProtocol next = packet.nextProtocol();
        protocol(embedded, next != null ? next : protocol);
        ((Packet<PacketListener>) packet).handle(c.getPacketListener());
    }
}
