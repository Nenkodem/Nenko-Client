package pl.nenko.client;

import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientConfigurationPacketListenerImpl;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.configuration.ConfigurationProtocols;

/** Sztuczne polaczenie dla odtwarzacza replaya (czesc zalezna od wersji gry). */
final class ReplayLink {
    private ReplayLink() {
    }

    static EmbeddedChannel open(Minecraft mc, Connection c, GameProfile profile) {
        return new EmbeddedChannel(new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel channel) {
                Connection.configureInMemoryPipeline(channel.pipeline(), PacketFlow.CLIENTBOUND);
                c.configurePacketHandler(channel.pipeline());
                // odpowiedzi klienta (np. Fabric API) nie ida nigdzie: polykamy wszystko, w tym zadania zmiany protokolu
                channel.pipeline().addLast("nenko_sink", new io.netty.channel.ChannelOutboundHandlerAdapter() {
                    @Override
                    public void write(io.netty.channel.ChannelHandlerContext ctx, Object msg, io.netty.channel.ChannelPromise promise) {
                        // gubimy tylko pakiety i zadania zmiany kodera; zadania dekodera musza dojsc do "inbound_config"
                        if (msg instanceof net.minecraft.network.protocol.Packet
                                || msg instanceof net.minecraft.network.UnconfiguredPipelineHandler.OutboundConfigurationTask) {
                            promise.setSuccess();
                            return;
                        }
                        ctx.write(msg, promise);
                    }
                });
            }
        });
    }

    static void listen(Minecraft mc, Connection c, GameProfile profile) {
        CommonListenerCookie cookie = Compat.cookie(mc, profile);
        c.setupInboundProtocol(ConfigurationProtocols.CLIENTBOUND, new ClientConfigurationPacketListenerImpl(mc, c, cookie));
        c.setupOutboundProtocol(ConfigurationProtocols.SERVERBOUND);
    }

    static void feed(Connection c, EmbeddedChannel channel, char phase, byte[] data) {
        channel.writeInbound(Unpooled.wrappedBuffer(data));
    }
}
