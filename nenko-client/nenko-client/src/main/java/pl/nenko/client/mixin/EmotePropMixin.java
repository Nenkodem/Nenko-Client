package pl.nenko.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.injection.Coerce;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.EmoteProps;
import pl.nenko.client.Emotes;

/** Emotki: gitara i tuba z konfetti na postaci (dopinane do warstwy przedmiotow w rekach). */
@Mixin(ItemInHandLayer.class)
public abstract class EmotePropMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V", at = @At("HEAD"), require = 0)
    private void nenko$prop(PoseStack pose, SubmitNodeCollector collector, int light, @Coerce Object state,
                            float yRot, float xRot, CallbackInfo ci) {
        Emotes.Emote emote = state instanceof AvatarRenderState player && !player.isInvisible
                ? Emotes.active(player.id) : null;
        EmoteProps.Prop prop = emote == null ? null : EmoteProps.of(emote);
        Object model = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if (prop == null || !(model instanceof HumanoidModel<?> humanoid)) {
            return;
        }
        pose.pushPose();
        (prop.onArm ? humanoid.rightArm : humanoid.body).translateAndRotate(pose);
        collector.submitModelPart(prop.model(), pose, RenderTypes.entityCutout(EmoteProps.TEXTURE), light,
                OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }
}
