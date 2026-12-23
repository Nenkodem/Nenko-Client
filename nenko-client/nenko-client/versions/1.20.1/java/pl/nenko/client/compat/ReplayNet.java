package pl.nenko.client.compat;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;

/** Zapis pakietow replaya starym protokolem (przed ProtocolInfo). */
public final class ReplayNet {
    private ReplayNet() {
    }

    public static Object phaseOf(PacketListener listener) {
        if (listener instanceof net.minecraft.client.multiplayer.ClientPacketListener) {
            return ConnectionProtocol.PLAY;
        }
        return null;
    }

    public static boolean isStart(Object phase) {
        return phase == START;
    }

    public static boolean isPlay(Object phase) {
        return phase == ConnectionProtocol.PLAY;
    }

    private static final ConnectionProtocol START = ConnectionProtocol.PLAY;

    public static boolean isConfig(Object phase) {
        return false;
    }

    public static void encode(ByteBuf out, Packet<?> packet) {
        FriendlyByteBuf buf = new FriendlyByteBuf(out);
        buf.writeVarInt(ConnectionProtocol.PLAY.getPacketId(PacketFlow.CLIENTBOUND, packet));
        packet.write(buf);
    }
}
