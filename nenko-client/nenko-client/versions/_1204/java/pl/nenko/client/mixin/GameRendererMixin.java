package pl.nenko.client.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.module.impl.ZoomModule;

/** Zoom: plynnie zmienia FOV zamiast przeskakiwac. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true, require = 1)
    private void nenko$fov(Camera camera, float partialTick, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        cir.setReturnValue((double) ZoomModule.modifyFov((float) (double) cir.getReturnValue()));
    }

    /** Po F1 (ukryte GUI) hak HUD sie nie wykonuje, wiec zrzut do FaceTime robimy na koncu klatki. */
    @Inject(method = "render", at = @At("TAIL"), require = 1)
    private void nenko$callCapture(float partialTick, long nanoTime, boolean renderLevel, CallbackInfo ci) {
        if (net.minecraft.client.Minecraft.getInstance().options.hideGui) {
            pl.nenko.client.CallManager.captureHook();
        }
        pl.nenko.client.CallManager.pollInput();
        pl.nenko.client.LocalView.afterFrame();
    }

    /** W naszym drugim renderze (FaceTime) nie rysujemy swojej reki. */
    @Inject(method = "renderItemInHand", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$noHand(com.mojang.blaze3d.vertex.PoseStack poseStack, Camera camera, float partialTick, CallbackInfo ci) {
        if (pl.nenko.client.LocalView.rendering()) {
            ci.cancel();
        }
    }
}
