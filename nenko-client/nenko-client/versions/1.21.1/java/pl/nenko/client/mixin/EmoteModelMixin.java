package pl.nenko.client.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.Emotes;

/** Emotki: poza rak i nog (takze na zbroi). */
@Mixin(HumanoidModel.class)
public abstract class EmoteModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"), require = 0)
    private void nenko$emote(LivingEntity entity, float swing, float swingAmount, float age, float headYaw, float headPitch, CallbackInfo ci) {
        if (entity instanceof Player) {
            HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
            Emotes.pose(model, entity.getId());
            // w tych wersjach czapka to osobna czesc, kopiowana z glowy
            model.hat.copyFrom(model.head);
        }
    }
}
