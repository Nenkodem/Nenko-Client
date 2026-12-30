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
import pl.nenko.client.BendRig;
import pl.nenko.client.EmoteProps;
import pl.nenko.client.Emotes;

/** Emotki: gitara i tuba z konfetti na postaci (dopinane do warstwy przedmiotow w rekach). */
@Mixin(ItemInHandLayer.class)
public abstract class EmotePropMixin {
    @Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ArmedEntityRenderState;FF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$prop(PoseStack pose, SubmitNodeCollector collector, int light, @Coerce Object state,
                            float yRot, float xRot, CallbackInfo ci) {
        // lokcie i kolana: wlasne polowki konczyn zamiast zwyklych, bez przedmiotow w rekach
        int id = state instanceof AvatarRenderState player && !player.isInvisible ? player.id : -1;
        Object parent = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if (parent instanceof HumanoidModel<?> bendModel) {
            Emotes.Limbs bend = id < 0 ? null : Emotes.bent(id, bendModel);
            var bender = bend == null ? null : BendRig.player(id);
            if (bender != null) {
                var skin = BendRig.skin(bender);
                BendRig.draw(pose, bend, BendRig.slim(bender), part -> collector.submitModelPart(part, pose, RenderTypes.entityTranslucent(skin), light,
                    OverlayTexture.NO_OVERLAY, null));
                ci.cancel();
                return;
            }
        }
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
