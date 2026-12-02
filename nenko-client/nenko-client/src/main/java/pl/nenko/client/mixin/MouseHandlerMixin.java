package pl.nenko.client.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ZoomModule;

/** Zoom: kolko myszy zmienia przyblizenie (zamiast przewijac pasek przedmiotow). */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$scroll(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (ZoomModule.onScroll(yOffset)) {
            ci.cancel();
        }
    }
}
