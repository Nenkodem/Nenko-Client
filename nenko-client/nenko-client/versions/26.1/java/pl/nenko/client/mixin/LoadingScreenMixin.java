package pl.nenko.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.BackgroundReload;

/** Bez ekranu ladowania takze przy starcie gry (patrz BackgroundReload). */
@Mixin(LoadingOverlay.class)
public abstract class LoadingScreenMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
    private void nenko$cover(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        BackgroundReload.coverStartup(graphics, ((LoadingOverlayAccessor) (Object) this).nenko$reload());
    }
}
