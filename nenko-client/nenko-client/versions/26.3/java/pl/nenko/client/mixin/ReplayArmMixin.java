package pl.nenko.client.mixin;

import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** W 26.3+ reka w pierwszej osobie jest budowana z innego stanu renderowania - na razie bez podmiany skorki. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class ReplayArmMixin {
}
