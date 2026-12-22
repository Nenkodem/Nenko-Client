package pl.nenko.client.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import net.minecraft.network.protocol.game.ClientboundOpenSignEditorPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ReplayPlayer;

/** W replayu okna otwierane przez nagrywajacego (skrzynki, ksiazki, tabliczki...) nie otwieraja sie u ogladajacego. */
@Mixin(ClientPacketListener.class)
public abstract class ReplayNoOpenScreenMixin {
    @Inject(method = "handleOpenScreen", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$screen(ClientboundOpenScreenPacket packet, CallbackInfo ci) {
        if (ReplayPlayer.isPlaying() && !ReplayPlayer.openAllowed()) {
            ReplayPlayer.noteOpen(packet);
            ci.cancel();
        }
    }

    @Inject(method = "handleContainerContent", at = @At("HEAD"), require = 0)
    private void nenko$content(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        if (ReplayPlayer.isPlaying()) {
            ReplayPlayer.noteContent(packet);
        }
    }

    @Inject(method = "handleContainerSetSlot", at = @At("HEAD"), require = 0)
    private void nenko$slot(ClientboundContainerSetSlotPacket packet, CallbackInfo ci) {
        if (ReplayPlayer.isPlaying()) {
            ReplayPlayer.noteSlot(packet);
        }
    }

    @Inject(method = "handleOpenBook", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$book(ClientboundOpenBookPacket packet, CallbackInfo ci) {
        if (ReplayPlayer.isPlaying()) {
            ci.cancel();
        }
    }

    @Inject(method = "handleOpenSignEditor", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$sign(ClientboundOpenSignEditorPacket packet, CallbackInfo ci) {
        if (ReplayPlayer.isPlaying()) {
            ci.cancel();
        }
    }
}
