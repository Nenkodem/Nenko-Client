package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ReplayPlayer;
import pl.nenko.client.module.impl.FreelookModule;

/** Freelook: ruch myszki obraca kamera, a nie gracza. Niski priorytet = dziala przed innymi modami. */
@Mixin(value = Entity.class, priority = 500)
public abstract class EntityTurnMixin {

    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void nenko$freelookTurn(double yaw, double pitch, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();

        // replay w widoku gracza: kamera jest zablokowana, myszka jej nie obraca
        if ((Object) this == mc.player && ReplayPlayer.isPlaying() && ReplayPlayer.isFirstPerson()) {
            if (ReplayPlayer.isFlying()) {
                ReplayPlayer.flyTurn(yaw, pitch);
            }
            ci.cancel();
            return;
        }
        if ((Object) this == mc.player && FreelookModule.isActive()) {
            FreelookModule.onTurn(yaw, pitch);
            ci.cancel();
        }
    }
}
