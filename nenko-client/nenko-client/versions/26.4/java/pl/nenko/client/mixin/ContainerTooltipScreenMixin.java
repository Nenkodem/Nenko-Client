package pl.nenko.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ContainerTooltipModule;

/** 26.4: gdy zadna podpowiedz slotu nie byla rysowana (brak slotu pod kursorem), dorysowuje zablokowany podglad. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerTooltipScreenMixin {
    @Shadow
    protected abstract SlotWidget getHoveredSlot();

    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void nenko$idle(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        SlotWidget widget = getHoveredSlot();
        ContainerTooltipModule.renderIfIdle((AbstractContainerScreen<?>) (Object) this,
                widget == null ? null : widget.slot(), graphics, graphics.mouseX(), graphics.mouseY());
    }
}
