package pl.nenko.client.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.nenko.client.module.impl.FreelookModule;

/**
 * Freelook: gdy jest aktywny, kazde ustawienie obrotu kamery dostaje yaw/pitch ustawione myszka,
 * a gracz dalej patrzy tam, gdzie patrzyl. Wysoki priorytet = nasz kod dziala po innych modach.
 */
@Mixin(value = Camera.class, priority = 2000)
public abstract class CameraMixin {

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float nenko$yaw(float yaw) {
        return FreelookModule.isActive() ? FreelookModule.getYaw() : yaw;
    }

    @ModifyVariable(method = "setRotation(FF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float nenko$pitch(float pitch) {
        return FreelookModule.isActive() ? FreelookModule.getPitch() : pitch;
    }
}
