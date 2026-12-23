package pl.nenko.client.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.CapeManager;

/** Podmienia peleryne i elytre wlascicieli Nenko Client. */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerCapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$cape(CallbackInfoReturnable<PlayerSkin> cir) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (pl.nenko.client.ReplayPlayer.isBody(this) && mc.player != null) {
            // kopia nagrywajacego w replayu ma jego skorke i peleryne
            cir.setReturnValue(mc.player.getSkin());
            return;
        }
        AbstractClientPlayer other = pl.nenko.client.ReplayPlayer.spectatedPlayer();
        if (pl.nenko.client.compat.Arm.drawing && other != null && other != (Object) this) {
            cir.setReturnValue(other.getSkin());
            return;
        }
        PlayerSkin base = cir.getReturnValue();
        PlayerSkin skin = CapeManager.apply(((net.minecraft.world.entity.Entity) (Object) this).getUUID(), base);
        if (skin != base) {
            cir.setReturnValue(skin);
        }
    }
}
