package pl.nenko.client.neo.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.HudRenderCallback;

@Mixin(Gui.class)
public class ForgeHudMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void nenko$renderHud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        HudRenderCallback.EVENT.listeners().forEach(l -> l.onHudRender(graphics, delta));
    }
}
