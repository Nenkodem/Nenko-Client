package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ContainerTooltipModule;

/** W 26.4 sloty sa widgetami: podmieniamy podpowiedz najechanego slotu na siatke 9x3 (Shulker Tooltip). */
@Mixin(SlotWidget.class)
public abstract class ContainerTooltipMixin {
    @Shadow
    private Slot slot;

    @Inject(method = "extractTooltipForNextRenderPass", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$shulker(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        // ta metoda jest wolana dla kazdego slotu, wiec bierzemy pod uwage tylko slot pod kursorem
        AbstractWidget self = (AbstractWidget) (Object) this;
        int mx = graphics.mouseX();
        int my = graphics.mouseY();
        if (mx < self.getX() || mx >= self.getX() + self.getWidth() || my < self.getY() || my >= self.getY() + self.getHeight()) {
            return;
        }
        if (Minecraft.getInstance().gui.screen() instanceof AbstractContainerScreen<?> screen
                && ContainerTooltipModule.render(screen, slot, graphics, graphics.mouseX(), graphics.mouseY())) {
            ci.cancel();
        }
    }
}
