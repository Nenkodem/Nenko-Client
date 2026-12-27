package pl.nenko.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FaceTime: zapamietuje ustawienia shaderow z pozycja kamery, zeby drugi widok mial wlasne. */
@Mixin(GlobalSettingsUniform.class)
public abstract class GlobalsMixin {
    @Inject(method = "update", at = @At("HEAD"), require = 0)
    private void nenko$remember(int w, int h, double glint, long gameTime, DeltaTracker delta, int blur, Camera camera, boolean rgss,
            CallbackInfo ci) {
        if (!pl.nenko.client.LocalView.rendering()) {
            GlobalSettingsUniform self = (GlobalSettingsUniform) (Object) this;
            pl.nenko.client.LocalViewGlobals.remember(w, h,
                    (vw, vh, view) -> self.update(vw, vh, glint, gameTime, delta, blur, (Camera) view, rgss));
        }
    }
}
