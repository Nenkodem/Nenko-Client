package pl.nenko.client.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.ClientSettings;

/** Losowy wariant modelu (np. 4 obroty trawy) zalezy od ziarna pozycji: stale ziarno = zawsze ten sam. */
@Mixin(BlockBehaviour.BlockStateBase.class)
public class TextureRotationMixin {
    @Inject(method = "getSeed", at = @At("HEAD"), cancellable = true)
    private void nenko$fixedSeed(BlockPos pos, CallbackInfoReturnable<Long> cir) {
        if (ClientSettings.noTextureRotation) {
            cir.setReturnValue(42L);
        }
    }
}
