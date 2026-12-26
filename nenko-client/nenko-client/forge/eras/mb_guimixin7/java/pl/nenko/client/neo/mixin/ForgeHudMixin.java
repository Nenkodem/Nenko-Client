package pl.nenko.client.neo.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.hud.HudElementRegistry;

@Mixin(Gui.class)
public class ForgeHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void nenko$renderHud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        HudElementRegistry.ELEMENTS.forEach(a -> a.element().render(graphics, delta));
        HudElementRegistry.LAST.forEach(h -> h.render(graphics, delta));
    }
}
