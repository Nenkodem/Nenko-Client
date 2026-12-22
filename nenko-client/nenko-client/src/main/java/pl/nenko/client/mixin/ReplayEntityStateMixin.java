package pl.nenko.client.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ReplayPlayer;

/** W replayu plywanie postaci nagrywajacego bierzemy z nagrania, a nie z tego, czy stoi w wodzie. */
@Mixin(Entity.class)
public abstract class ReplayEntityStateMixin {
    @Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$keepSwimming(CallbackInfo ci) {
        if (ReplayPlayer.controlled(this)) {
            ci.cancel();
        }
    }
}
