package pl.nenko.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** W 26.2+ glowny cel renderowania jest w GameRenderer. */
@Mixin(GameRenderer.class)
public interface MinecraftTargetMixin {
    @Mutable
    @Accessor("mainRenderTarget")
    void nenko$setMainTarget(RenderTarget target);
}
