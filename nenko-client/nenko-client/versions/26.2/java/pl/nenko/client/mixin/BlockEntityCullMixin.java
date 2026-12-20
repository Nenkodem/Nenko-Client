package pl.nenko.client.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.Perf;

/** Nie rysuje dalekich skrzyn, znakow, lozek itp. (1.21.10 i nowsze: etap przygotowania obrazu). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityCullMixin {
    @SuppressWarnings("rawtypes")
    @Inject(method = "tryExtractRenderState", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$cull(BlockEntity be, float partialTick, ModelFeatureRenderer.CrumblingOverlay overlay,
                            boolean extra, CallbackInfoReturnable cir) {
        if (Perf.skipBlockEntity(be)) {
            cir.setReturnValue(null);
        }
    }
}
