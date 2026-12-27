package pl.nenko.client.mixin;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.Emotes;

/** Emotki: poza rak i nog (takze na zbroi, bo ona korzysta z tego samego modelu). */
@Mixin(HumanoidModel.class)
public abstract class EmoteModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"), require = 0)
    private void nenko$emote(HumanoidRenderState state, CallbackInfo ci) {
        if (state instanceof AvatarRenderState player) {
            Emotes.pose((HumanoidModel<?>) (Object) this, player.id);
        }
    }
}
