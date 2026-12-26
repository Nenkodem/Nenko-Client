package pl.nenko.client.neo.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.neo.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Ticki z wlasnego mixina: na czesci wersji Forge zdarzenia ClientTickEvent przestaja przychodzic po wejsciu do swiata. */
@Mixin(Minecraft.class)
public class ForgeTickMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void nenko$startTick(CallbackInfo ci) {
        ClientTickEvents.START_CLIENT_TICK.listeners().forEach(l -> l.tick((Minecraft) (Object) this));
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void nenko$endTick(CallbackInfo ci) {
        ClientTickEvents.END_CLIENT_TICK.listeners().forEach(l -> l.tick((Minecraft) (Object) this));
    }
}
