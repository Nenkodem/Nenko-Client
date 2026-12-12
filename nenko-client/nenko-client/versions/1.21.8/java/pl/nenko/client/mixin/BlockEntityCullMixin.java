package pl.nenko.client.mixin;

import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;

/** Pusty (nowy sposob rysowania encji blokowych jest dopiero od 1.21.10). */
@Mixin(BlockEntityRenderDispatcher.class)
public abstract class BlockEntityCullMixin {
}
