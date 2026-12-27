package pl.nenko.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.Emotes;

/** Emotki: obrot i podskok calej postaci. */
@Mixin(LivingEntityRenderer.class)
public abstract class EmoteRotationMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("TAIL"), require = 0)
    private void nenko$emote(LivingEntity entity, PoseStack pose, float bob, float bodyRot, float partialTick, float scale, CallbackInfo ci) {
        if (entity instanceof Player) {
            Emotes.transform(pose, entity.getId());
        }
    }
}
