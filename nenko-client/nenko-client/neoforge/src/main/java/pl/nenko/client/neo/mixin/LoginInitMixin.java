package pl.nenko.client.neo.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientHandshakePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.neo.fabric.api.client.networking.v1.ClientLoginConnectionEvents;

@Mixin(ClientHandshakePacketListenerImpl.class)
public abstract class LoginInitMixin {
    @Inject(method = "<init>", at = @At("TAIL"))
    private void nenko$loginInit(CallbackInfo ci) {
        ClientHandshakePacketListenerImpl self = (ClientHandshakePacketListenerImpl) (Object) this;
        for (ClientLoginConnectionEvents.Init listener : ClientLoginConnectionEvents.INIT.listeners()) {
            listener.onInit(self, Minecraft.getInstance());
        }
    }
}
