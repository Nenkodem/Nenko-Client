package pl.nenko.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.Perf;

/** Nie rysuje dalekich skrzyn, znakow, lozek itp. (1.21.8 i starsze). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityCullLegacyMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$cull(BlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffers, CallbackInfo ci) {
        if (Perf.skipBlockEntity(be)) {
            ci.cancel();
        }
    }
}
