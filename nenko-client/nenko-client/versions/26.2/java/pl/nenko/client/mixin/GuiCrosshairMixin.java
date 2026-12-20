package pl.nenko.client.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.CrosshairModule;

/** Gdy wlaczony jest modul Crosshair, vanillowy celownik nie jest rysowany (rysuje go modul). */
@Mixin(Hud.class)
public abstract class GuiCrosshairMixin {
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$hideCrosshair(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (CrosshairModule.replacesVanilla()) {
            ci.cancel();
        }
    }
}
