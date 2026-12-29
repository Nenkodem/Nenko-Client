package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.CapeManager;
import pl.nenko.client.ReplayPlayer;

/** Podmienia peleryne i elytre wlascicieli Nenko Client (1.20.1). */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerCapeMixin {
    @Inject(method = "getSkinTextureLocation", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$skin(CallbackInfoReturnable<ResourceLocation> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (ReplayPlayer.isBody(this) && mc.player != null) {
            cir.setReturnValue(mc.player.getSkinTextureLocation());
            return;
        }
        if ((Object) this == mc.player && pl.nenko.client.SkinLibrary.changedSkin != null) {
            cir.setReturnValue(pl.nenko.client.SkinLibrary.changedSkin);
        }
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        if (pl.nenko.client.compat.Arm.drawing && other != null && other != (Object) this) {
            cir.setReturnValue(other.getSkinTextureLocation());
        }
    }

    @Inject(method = "getModelName", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$model(CallbackInfoReturnable<String> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (ReplayPlayer.isBody(this) && mc.player != null) {
            cir.setReturnValue(mc.player.getModelName());
            return;
        }
        if ((Object) this == mc.player && pl.nenko.client.SkinLibrary.changedSkin != null) {
            cir.setReturnValue(pl.nenko.client.SkinLibrary.changedSlim ? "slim" : "default");
        }
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        if (pl.nenko.client.compat.Arm.drawing && other != null && other != (Object) this) {
            cir.setReturnValue(other.getModelName());
        }
    }

    @Inject(method = "getCloakTextureLocation", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$cape(CallbackInfoReturnable<ResourceLocation> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (ReplayPlayer.isBody(this) && mc.player != null) {
            cir.setReturnValue(mc.player.getCloakTextureLocation());
            return;
        }
        if (nenko$owner()) {
            cir.setReturnValue(new ResourceLocation("nenkoclient", "textures/cape/nenko.png"));
        }
    }

    @Inject(method = "getElytraTextureLocation", at = @At("RETURN"), cancellable = true, require = 0)
    private void nenko$elytra(CallbackInfoReturnable<ResourceLocation> cir) {
        Minecraft mc = Minecraft.getInstance();
        if (ReplayPlayer.isBody(this) && mc.player != null) {
            cir.setReturnValue(mc.player.getElytraTextureLocation());
            return;
        }
        if (nenko$owner()) {
            cir.setReturnValue(new ResourceLocation("nenkoclient", "textures/cape/nenko_elytra.png"));
        }
    }

    private boolean nenko$owner() {
        java.util.UUID id = ((net.minecraft.world.entity.Entity) (Object) this).getUUID();
        return CapeManager.owns(id) && CapeManager.worn(id);
    }
}
