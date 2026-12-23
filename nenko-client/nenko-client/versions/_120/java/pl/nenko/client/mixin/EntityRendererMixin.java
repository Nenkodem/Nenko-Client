package pl.nenko.client.mixin;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import pl.nenko.client.NenkoNet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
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

    /** 1.20.x nie ma getNameTag: podmieniamy napis przekazywany do renderNameTag. */
    @ModifyVariable(method = "renderNameTag", at = @At("HEAD"), argsOnly = true, require = 0)
    private Component nenko$tntText(Component name, Entity entity) {
        Component tag = TntTimerModule.tagFor(entity, 0.0);
        if (tag != null) {
            return tag;
        }
        // nametag serwera (armor stand na graczu): ikona Nenko trafia do niego, zamiast drugiego nametagu
        if (entity.getVehicle() instanceof Player rider && name != null
                && pl.nenko.client.module.impl.NametagModule.isServerTag(entity)
                && pl.nenko.client.module.impl.NametagModule.badgeEnabled() && NenkoNet.isNenko(rider.getUUID())) {
            return net.minecraft.network.chat.Component.empty().append(NenkoNet.badge()).append(name);
        }
        // logo Nenko Client przed nickiem graczy, ktorzy tez uzywaja clienta
        if (entity instanceof Player player && name != null
                && pl.nenko.client.module.impl.NametagModule.badgeEnabled() && NenkoNet.isNenko(player.getUUID())) {
            return net.minecraft.network.chat.Component.empty().append(NenkoNet.badge()).append(name);
        }
        return name;
    }
}
