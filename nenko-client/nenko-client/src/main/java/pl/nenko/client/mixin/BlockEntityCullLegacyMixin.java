package pl.nenko.client.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/** Pusty (starsze wersje maja swoj odpowiednik w nakladce). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityCullLegacyMixin {
}
