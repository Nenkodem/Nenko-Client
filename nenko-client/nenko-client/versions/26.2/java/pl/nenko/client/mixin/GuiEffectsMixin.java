package pl.nenko.client.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.EffectTimerWidget;

/** Ukrywa vanillowe ikonki efektow, gdy wlaczony jest Effect Timer (rysuje on wlasne, z licznikiem). */
@Mixin(Hud.class)
public abstract class GuiEffectsMixin {

    @Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$hideVanillaEffects(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (EffectTimerWidget.replacesVanilla()) {
            ci.cancel();
        }
    }
}
