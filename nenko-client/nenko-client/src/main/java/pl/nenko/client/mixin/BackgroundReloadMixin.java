package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.BackgroundReload;

import java.util.concurrent.CompletableFuture;

@Mixin(Minecraft.class)
public abstract class BackgroundReloadMixin {
    @Inject(method = "reloadResourcePacks", at = @At("HEAD"), cancellable = true)
    private void nenko$wait(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        CompletableFuture<Void> waiting = BackgroundReload.queue();
        if (waiting != null) {
            cir.setReturnValue(waiting);
        }
    }
}
