package pl.nenko.client.mixin;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.ProtocolInfo;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.network.protocol.common.ClientboundResourcePackPopPacket;
import net.minecraft.network.protocol.common.ClientboundResourcePackPushPacket;
import pl.nenko.client.ReplayPlayer;
import pl.nenko.client.ReplayRecorder;

/** Podsluch pakietow przychodzacych dla modulu Replay. */
@Mixin(Connection.class)
public abstract class ConnectionRecordMixin {
    @Unique
    private ProtocolInfo<?> nenko$inInfo;

    @Inject(method = "setupInboundProtocol", at = @At("HEAD"))
    private <T extends PacketListener> void nenko$setup(ProtocolInfo<T> info, T listener, CallbackInfo ci) {
        nenko$inInfo = info;
        ReplayRecorder.onInbound((Connection) (Object) this, info);
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
            at = @At("HEAD"))
    private void nenko$read(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        ProtocolInfo<?> info = nenko$inInfo;
        if (info != null) {
            ReplayRecorder.onPacket((Connection) (Object) this, info, packet);
        }
    }

    /** Odtwarzacz replayu pomija paczki zasobow z serwera (nie maja jak sie pobrac, a tylko by przeszkadzaly). */
    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
            at = @At("HEAD"), cancellable = true)
    private void nenko$skipPacks(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        if ((packet instanceof ClientboundResourcePackPushPacket || packet instanceof ClientboundResourcePackPopPacket)
                && ReplayPlayer.owns((Connection) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "channelInactive", at = @At("HEAD"))
    private void nenko$inactive(ChannelHandlerContext context, CallbackInfo ci) {
        ReplayRecorder.onClosed((Connection) (Object) this);
    }
}
