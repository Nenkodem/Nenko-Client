package pl.nenko.client.mixin;

import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ServerDrag;

/** Lista serwerow: przytrzymanie serwera lewym przyciskiem i przeciagniecie zmienia jego kolejnosc (zamiast strzalek). */
@Mixin(JoinMultiplayerScreen.class)
public abstract class ServerListDragMixin {
    @Shadow
    protected ServerSelectionList serverSelectionList;

    @Inject(method = "tick", at = @At("TAIL"), require = 0)
    private void nenko$drag(CallbackInfo ci) {
        ServerDrag.tick((JoinMultiplayerScreen) (Object) this, serverSelectionList);
    }
}
