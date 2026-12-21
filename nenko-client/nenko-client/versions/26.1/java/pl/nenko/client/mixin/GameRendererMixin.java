package pl.nenko.client.mixin;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Zoom: plynnie zmienia FOV zamiast przeskakiwac. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /** Po F1 (ukryte GUI) hak HUD sie nie wykonuje, wiec zrzut do FaceTime robimy na koncu klatki. */
    @Inject(method = "render", at = @At("TAIL"), require = 0)
    private void nenko$callCapture(net.minecraft.client.DeltaTracker deltaTracker, boolean advance, CallbackInfo ci) {
        if (net.minecraft.client.Minecraft.getInstance().options.hideGui) {
            pl.nenko.client.CallManager.captureHook();
        }
        pl.nenko.client.CallManager.pollInput();
        pl.nenko.client.LocalView.afterFrame();
    }

    /** W naszym drugim renderze (FaceTime) nie rysujemy swojej reki. */
    @Inject(method = "renderItemInHand(FZLorg/joml/Matrix4f;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$noHand(float partialTick, boolean sleeping, org.joml.Matrix4f matrix, CallbackInfo ci) {
        if (pl.nenko.client.LocalView.rendering()) {
            ci.cancel();
        }
    }
}
