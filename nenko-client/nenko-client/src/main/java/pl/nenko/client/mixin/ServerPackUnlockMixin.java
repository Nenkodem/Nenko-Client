package pl.nenko.client.mixin;

import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.ServerPackOrder;

/** Paczka serwera nie jest przypieta na gorze: wlasne paczki mozna przesunac nad nia. */
@Mixin(Pack.class)
public abstract class ServerPackUnlockMixin {
    @Inject(method = "isFixedPosition", at = @At("HEAD"), cancellable = true)
    private void nenko$unlock(CallbackInfoReturnable<Boolean> cir) {
        if (ServerPackOrder.isServer(((Pack) (Object) this).getId())) {
            cir.setReturnValue(false);
        }
    }
}
