package pl.nenko.client.mixin;

import com.mojang.blaze3d.platform.FramerateLimitTracker;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Compat;

/** Dynamiczne FPS (opcjonalne): nizszy limit klatek, gdy okno gry jest nieaktywne albo zminimalizowane. */
@Mixin(FramerateLimitTracker.class)
public abstract class FramerateMixin {
    @Inject(method = "getFramerateLimit", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$dynamicFps(CallbackInfoReturnable<Integer> cir) {
        if (!ClientSettings.dynamicFps) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) {
            return;
        }
        boolean minimized = GLFW.glfwGetWindowAttrib(Compat.windowHandle(mc.getWindow()), GLFW.GLFW_ICONIFIED) == GLFW.GLFW_TRUE;
        if (minimized) {
            cir.setReturnValue(ClientSettings.dynFpsMinimized);
        } else if (!mc.isWindowActive()) {
            cir.setReturnValue(ClientSettings.dynFpsInactive);
        }
    }
}
