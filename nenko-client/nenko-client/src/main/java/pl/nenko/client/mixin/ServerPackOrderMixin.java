package pl.nenko.client.mixin;

import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.ServerPackOrder;

import java.util.List;

@Mixin(PackRepository.class)
public abstract class ServerPackOrderMixin {
    @Inject(method = "rebuildSelected", at = @At("RETURN"), cancellable = true)
    private void nenko$order(CallbackInfoReturnable<List<Pack>> cir) {
        cir.setReturnValue(ServerPackOrder.apply(cir.getReturnValue()));
    }
}
