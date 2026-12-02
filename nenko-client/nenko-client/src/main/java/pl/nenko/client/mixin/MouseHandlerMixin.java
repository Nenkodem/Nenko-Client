
package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ZoomModule;

@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {

    @Inject(
            method = "onScroll(JDD)V",
            at = @At("HEAD"),
            cancellable = true,
            require = 1
    )
    private void nenko$scroll(
            long window,
            double xOffset,
            double yOffset,
            CallbackInfo ci
    ) {
        Minecraft mc = Minecraft.getInstance();

        if (mc.screen != null) {
            return;
        }

        if (ZoomModule.onScroll(yOffset)) {
            ci.cancel();
        }
    }
}
