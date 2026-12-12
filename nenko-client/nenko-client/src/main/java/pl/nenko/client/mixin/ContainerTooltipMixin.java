package pl.nenko.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ContainerTooltipModule;

/** Podmienia podpowiedz shulkera w ekwipunku na siatke 9x3 (Shulker Tooltip). */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerTooltipMixin {
    @Shadow
    protected Slot hoveredSlot;

    @Inject(method = "renderTooltip", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$shulker(GuiGraphics graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (ContainerTooltipModule.render((AbstractContainerScreen<?>) (Object) this, hoveredSlot, graphics, mouseX, mouseY)) {
            ci.cancel();
        }
    }
}
