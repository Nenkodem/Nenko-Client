package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ScreenshotManager;

/** Wpis "Zapisano zrzut ekranu jako..." zastepujemy okienkiem z miniaturka (Screenshot Manager). */
@Mixin(ChatComponent.class)
public abstract class ScreenshotChatMixin {
    @Inject(method = "addClientSystemMessage(Lnet/minecraft/network/chat/Component;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$screenshot(Component message, CallbackInfo ci) {
        if (ScreenshotManager.interceptMessage(message)) {
            ci.cancel();
        }
    }
}
