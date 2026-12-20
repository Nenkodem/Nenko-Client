package pl.nenko.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import pl.nenko.client.ReplayPlayer;

/** W replayu, gdy patrzysz oczami innego gracza, rysujemy reke z przedmiotem (zwykly spectator jej nie pokazuje). */
@Mixin(GameRenderer.class)
public abstract class ReplayHandMixin {
    @Redirect(method = "renderItemInHand",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;getPlayerMode()Lnet/minecraft/world/level/GameType;"))
    private GameType nenko$showHand(MultiPlayerGameMode mode) {
        GameType real = mode.getPlayerMode();
        if (ReplayPlayer.isFlying()) {
            return GameType.SPECTATOR; // w locie swobodnym nie rysujemy zadnej reki
        }
        return real == GameType.SPECTATOR && ReplayPlayer.spectatingOther() ? GameType.SURVIVAL : real;
    }
}
