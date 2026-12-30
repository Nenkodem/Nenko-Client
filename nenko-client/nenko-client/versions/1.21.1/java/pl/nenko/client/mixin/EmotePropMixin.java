package pl.nenko.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$prop(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float swing,
                            float swingAmount, float partial, float age, float headYaw, float headPitch, CallbackInfo ci) {
        // lokcie i kolana: wlasne polowki konczyn zamiast zwyklych, bez przedmiotow w rekach
        int id = entity instanceof Player && !entity.isInvisible() ? entity.getId() : -1;
        Object parent = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if (parent instanceof HumanoidModel<?> bendModel) {
            Emotes.Limbs bend = id < 0 ? null : Emotes.bent(id, bendModel);
            var bender = bend == null ? null : BendRig.player(id);
            if (bender != null) {
                var skin = BendRig.skin(bender);
                BendRig.draw(pose, bend, BendRig.slim(bender), part -> part.render(pose, buffers.getBuffer(RenderType.entityTranslucent(skin)), light,
                    OverlayTexture.NO_OVERLAY));
                ci.cancel();
                return;
            }
        }
        Emotes.Emote emote = entity instanceof Player && !entity.isInvisible() ? Emotes.active(entity.getId()) : null;
        EmoteProps.Prop prop = emote == null ? null : EmoteProps.of(emote);
        Object model = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        if (prop == null || !(model instanceof HumanoidModel<?> humanoid)) {
            return;
        }
        pose.pushPose();
        (prop.onArm ? humanoid.rightArm : humanoid.body).translateAndRotate(pose);
        prop.model().render(pose, buffers.getBuffer(RenderType.entityCutout(EmoteProps.TEXTURE)), light,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
