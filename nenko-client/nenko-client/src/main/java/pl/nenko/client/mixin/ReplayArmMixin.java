package pl.nenko.client.mixin;

import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pl.nenko.client.ReplayPlayer;

/** Reka w pierwszej osobie ma skorke (i model) obserwowanego gracza, a nie nagrywajacego. */
@Mixin(ItemInHandRenderer.class)
public abstract class ReplayArmMixin {
    @Redirect(method = "renderPlayerArm",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/player/AbstractClientPlayer;getSkin()Lnet/minecraft/world/entity/player/PlayerSkin;"))
    private PlayerSkin nenko$skin(AbstractClientPlayer player) {
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        return (other != null ? other : player).getSkin();
    }

    @SuppressWarnings({"rawtypes"})
    @Redirect(method = "renderPlayerArm",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;getPlayerRenderer(Lnet/minecraft/client/player/AbstractClientPlayer;)Lnet/minecraft/client/renderer/entity/player/AvatarRenderer;"))
    private AvatarRenderer nenko$renderer(EntityRenderDispatcher dispatcher, AbstractClientPlayer player) {
        AbstractClientPlayer other = ReplayPlayer.spectatedPlayer();
        return dispatcher.getPlayerRenderer(other != null ? other : player);
    }
}
