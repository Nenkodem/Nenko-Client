package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.BackgroundReload;

/** Ladowanie w tle: nie pokazuj ekranu ladowania (patrz BackgroundReload). */
@Mixin(Minecraft.class)
public abstract class BackgroundOverlayMixin {
    @Inject(method = "setOverlay", at = @At("HEAD"), cancellable = true)
    private void nenko$background(Overlay overlay, CallbackInfo ci) {
        if (BackgroundReload.take(overlay)) {
            ci.cancel();
        }
    }
}
