package pl.nenko.client.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;

/** Pusty na starszych wersjach (tam podpowiedz rysuje ContainerTooltipMixin); wlasciwa tresc jest w nakladce 26.4. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerTooltipScreenMixin {
}
