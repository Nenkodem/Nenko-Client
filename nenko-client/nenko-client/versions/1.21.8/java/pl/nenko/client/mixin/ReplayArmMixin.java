package pl.nenko.client.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pl.nenko.client.ReplayPlayer;

/** Reka w pierwszej osobie ma skorke (i model) obserwowanego gracza, a nie nagrywajacego. */
@Mixin(ItemInHandRenderer.class)
public abstract class ReplayArmMixin {
    @Redirect(method = "renderPlayerArm",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/AbstractClientPlayer;getSkin()Lnet/minecraft/client/resources/PlayerSkin;"))
    private PlayerSkin nenko$skin(AbstractClientPlayer player) {
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        return (other != null ? other : player).getSkin();
    }

    @SuppressWarnings({"rawtypes"})
    @Redirect(method = "renderPlayerArm",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getRenderer(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/EntityRenderer;"))
    private EntityRenderer<?, ?> nenko$renderer(EntityRenderDispatcher dispatcher, Entity player) {
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        return dispatcher.getRenderer(other != null ? other : player);
    }
}
