package pl.nenko.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.module.impl.TntTimerWidget;

/**
 * TNT timer jako prawdziwy nametag w swiecie: napis jest przyczepiony do TNT i rysowany przez
 * vanillowy renderer nametagow, wiec sam sie zmniejsza z odlegloscia i obraca do kamery.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "shouldShowName", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$tntShow(Entity entity, double distanceSq, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && TntTimerWidget.tagFor(entity, distanceSq) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$tntText(Entity entity, CallbackInfoReturnable<Component> cir) {
        Component tag = TntTimerWidget.tagFor(entity, 0.0);
        if (tag != null) {
            cir.setReturnValue(tag);
        }
    }
}
