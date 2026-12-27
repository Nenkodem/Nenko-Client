package pl.nenko.client.mixin;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** FaceTime: przygotowanie stanu drugiej kamery. */
@Mixin(GameRenderer.class)
public interface LocalViewInvokerMixin {
    @Invoker("extractCamera")
    void nenko$extractCamera(DeltaTracker delta, float worldPartial, float cameraPartial);
}
