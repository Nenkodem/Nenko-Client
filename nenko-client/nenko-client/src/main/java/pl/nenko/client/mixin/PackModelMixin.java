package pl.nenko.client.mixin;

import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.ServerPackOrder;

import java.util.List;

@Mixin(PackSelectionModel.class)
public abstract class PackModelMixin {
    @Shadow
    private List<Pack> selected;

    @Inject(method = "commit", at = @At("HEAD"))
    private void nenko$remember(CallbackInfo ci) {
        ServerPackOrder.remember(selected);
    }
}
