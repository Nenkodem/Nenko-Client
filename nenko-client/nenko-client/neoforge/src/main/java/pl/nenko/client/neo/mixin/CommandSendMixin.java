package pl.nenko.client.neo.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.neo.fabric.api.client.message.v1.ClientSendMessageEvents;

@Mixin(ClientPacketListener.class)
public abstract class CommandSendMixin {
    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void nenko$allowCommand(String command, CallbackInfo ci) {
        for (ClientSendMessageEvents.AllowCommand listener : ClientSendMessageEvents.ALLOW_COMMAND.listeners()) {
            if (!listener.allow(command)) {
                ci.cancel();
                return;
            }
        }
    }
}
