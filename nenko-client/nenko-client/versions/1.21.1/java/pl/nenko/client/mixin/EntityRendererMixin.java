package pl.nenko.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import pl.nenko.client.NenkoNet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.module.impl.TntTimerModule;

/**
 * TNT timer jako prawdziwy nametag w swiecie: napis jest przyczepiony do TNT i rysowany przez
 * vanillowy renderer nametagow, wiec sam sie zmniejsza z odlegloscia i obraca do kamery.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "shouldShowName", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$tntShow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        double distanceSq = entity.distanceToSqr(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
        if (!cir.getReturnValueZ() && TntTimerModule.tagFor(entity, distanceSq) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$tntText(Entity entity, CallbackInfoReturnable<Component> cir) {
        Component tag = TntTimerModule.tagFor(entity, 0.0);
        if (tag != null) {
            cir.setReturnValue(tag);
            return;
        }
        // nametag serwera (armor stand na graczu): ikona Nenko trafia do niego, zamiast drugiego nametagu
        if (entity.getVehicle() instanceof Player rider && cir.getReturnValue() != null
                && pl.nenko.client.module.impl.NametagModule.isServerTag(entity)
                && pl.nenko.client.module.impl.NametagModule.badgeEnabled() && NenkoNet.isNenko(rider.getUUID())) {
            cir.setReturnValue(net.minecraft.network.chat.Component.empty().append(NenkoNet.badge()).append(cir.getReturnValue()));
            return;
        }
        // logo Nenko Client przed nickiem graczy, ktorzy tez uzywaja clienta
        if (entity instanceof Player player && cir.getReturnValue() != null
                && pl.nenko.client.module.impl.NametagModule.badgeEnabled() && NenkoNet.isNenko(player.getUUID())) {
            cir.setReturnValue(net.minecraft.network.chat.Component.empty().append(NenkoNet.badge()).append(cir.getReturnValue()));
        }
    }
}
