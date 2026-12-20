package pl.nenko.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;

/** W 26.4 sloty sa widgetami (brak pola hoveredSlot), Shulker Tooltip na razie nie dziala. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerTooltipMixin {
}
