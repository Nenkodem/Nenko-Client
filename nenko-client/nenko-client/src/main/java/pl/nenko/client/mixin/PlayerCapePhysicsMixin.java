package pl.nenko.client.mixin;

import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.CapeManager;

/** Fizyka peleryny Nenko: po tickach gracza modyfikuje ruch peleryny (tylko po stronie klienta). */
@Mixin(Player.class)
public abstract class PlayerCapePhysicsMixin {

    @Inject(method = "tick", at = @At("RETURN"), require = 0)
    private void nenko$capePhysics(CallbackInfo ci) {
        CapeManager.physics((Player) (Object) this);
    }
}
