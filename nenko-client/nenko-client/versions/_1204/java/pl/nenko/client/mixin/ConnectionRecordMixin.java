package pl.nenko.client.mixin;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ReplayRecorder;
import pl.nenko.client.compat.ReplayNet;

/** Podsluch pakietow przychodzacych dla modulu Replay (1.20.1-1.20.4). */
@Mixin(Connection.class)
public abstract class ConnectionRecordMixin {
    @Unique
    private Object nenko$phase;

    @Inject(method = "setListener", at = @At("HEAD"))
    private void nenko$listener(PacketListener listener, CallbackInfo ci) {
        Object phase = ReplayNet.phaseOf(listener);
        if (phase != null) {
            nenko$phase = phase;
            ReplayRecorder.onInbound((Connection) (Object) this, phase);
        }
    }

    @Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V",
            at = @At("HEAD"))
    private void nenko$read(ChannelHandlerContext context, Packet<?> packet, CallbackInfo ci) {
        Object phase = nenko$phase;
        if (phase != null) {
            ReplayRecorder.onPacket((Connection) (Object) this, phase, packet);
        }
    }

    @Inject(method = "channelInactive", at = @At("HEAD"))
    private void nenko$inactive(ChannelHandlerContext context, CallbackInfo ci) {
        ReplayRecorder.onClosed((Connection) (Object) this);
    }
}
