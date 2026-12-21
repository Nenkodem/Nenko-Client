package pl.nenko.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ReplayPlayer;

/** Podczas odtwarzania replaya nie mozna ruszac przedmiotow w ekwipunku. */
@Mixin(MultiPlayerGameMode.class)
public abstract class ReplayInventoryLockMixin {
    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$lockClick(int containerId, int slotId, int mouseButton, ClickType clickType, Player player, CallbackInfo ci) {
        if (ReplayPlayer.isPlaying()) {
            ci.cancel();
        }
    }
}
