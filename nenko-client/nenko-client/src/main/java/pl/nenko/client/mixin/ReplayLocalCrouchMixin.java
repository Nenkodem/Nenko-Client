package pl.nenko.client.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.ReplayPlayer;

/** Lokalny gracz liczy kucanie z wlasnych klawiszy; w replayu bierzemy je z nagrania (widac je np. w widoku z tylu, F5). */
@Mixin(LocalPlayer.class)
public abstract class ReplayLocalCrouchMixin {
    @Inject(method = "isCrouching", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$crouch(CallbackInfoReturnable<Boolean> cir) {
        if (ReplayPlayer.controlled(this)) {
            cir.setReturnValue(ReplayPlayer.recordedCrouching());
        }
    }
}
