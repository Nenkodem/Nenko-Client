package pl.nenko.client.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.module.impl.BorderlessModule;

/** Borderless Fullscreen: F11 i opcja Fullscreen przelaczaja okno bez ramki zamiast pelnego ekranu na wylacznosc. */
@Mixin(Window.class)
public abstract class WindowFullscreenMixin {
    @Inject(method = "toggleFullScreen()V", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$borderless(CallbackInfo ci) {
        if (BorderlessModule.toggleFullscreen()) {
            ci.cancel();
        }
    }

    @Inject(method = "isFullscreen()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$borderlessState(CallbackInfoReturnable<Boolean> cir) {
        if (BorderlessModule.applied()) {
            cir.setReturnValue(true);
        }
    }
}
