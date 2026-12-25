package pl.nenko.client.neo.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.neo.ForgeWorld;

@Mixin(LevelRenderer.class)
public class ForgeWorldMixin {
    @Inject(method = "renderBlockEntities", at = @At("RETURN"))
    private void nenko$renderWorld(PoseStack pose, MultiBufferSource.BufferSource buffers, MultiBufferSource.BufferSource crumbling, Camera camera,
                                   float partialTick, Frustum frustum, CallbackInfoReturnable<Boolean> cir) {
        ForgeWorld.render(pose, buffers, camera);
    }
}
