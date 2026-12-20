package pl.nenko.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ReplayPlayer;

/** Reka w pierwszej osobie ma skorke obserwowanego gracza, a nie nagrywajacego (26.3+: stan renderowania). */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ReplayArmMixin {
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"), require = 0)
    private void nenko$skin(float partialTick, PoseStack poseStack, SubmitNodeCollector collector,
                            PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState handsState, CallbackInfo ci) {
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        if (other != null && playerState != null && playerState.avatarRenderState != null) {
            playerState.avatarRenderState.skin = other.getSkin();
        }
    }
}
