package pl.nenko.client.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.KeyCombos;

/** Bind z kombinacja klawiszy dziala tylko, gdy pozostale klawisze kombinacji sa wcisniete. */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = {"isDown", "consumeClick"}, at = @At("RETURN"), cancellable = true)
    private void nenko$requireCombo(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !KeyCombos.held((KeyMapping) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
