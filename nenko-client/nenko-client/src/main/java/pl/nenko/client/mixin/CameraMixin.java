package pl.nenko.client.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;
import pl.nenko.client.module.impl.FreelookModule;

/** Freelook: podmienia obrot kamery na ten ustawiony myszka (gracz patrzy dalej tam, gdzie patrzyl). */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @ModifyArgs(
            method = "setup",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V", ordinal = 0),
            require = 1)
    private void nenko$rotation(Args args) {
        if (FreelookModule.isActive()) {
            args.set(0, FreelookModule.getYaw());
            args.set(1, FreelookModule.getPitch());
        }
    }
}
