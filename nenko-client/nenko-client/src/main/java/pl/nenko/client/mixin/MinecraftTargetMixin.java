package pl.nenko.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pozwala na chwile podmienic glowny cel renderowania (drugi render swiata do FaceTime). */
@Mixin(Minecraft.class)
public interface MinecraftTargetMixin {
    @Mutable
    @Accessor("mainRenderTarget")
    void nenko$setMainTarget(RenderTarget target);
}
