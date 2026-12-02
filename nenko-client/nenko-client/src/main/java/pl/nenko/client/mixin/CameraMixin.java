
package pl.nenko.client.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.FreelookModule;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Invoker("setRotation")
    protected abstract void nenko$setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void nenko$freelookCamera(CallbackInfo ci) {
        if (!FreelookModule.isActive()) {
            return;
        }

        nenko$setRotation(
            FreelookModule.getYaw(),
            FreelookModule.getPitch()
        );
    }
}
