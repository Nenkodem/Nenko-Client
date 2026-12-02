
package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.FreelookModule;

@Mixin(Entity.class)
public abstract class EntityTurnMixin {

    @Inject(method = "turn(DD)V", at = @At("HEAD"), cancellable = true)
    private void nenko$freelookTurn(double yaw, double pitch, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();

        if ((Object) this == mc.player && FreelookModule.isActive()) {
            FreelookModule.onTurn(yaw, pitch);
            ci.cancel();
        }
    }
}
