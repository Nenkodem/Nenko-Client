package pl.nenko.client.mixin;

import net.minecraft.client.gui.screens.packs.PackSelectionScreen;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.PackDrag;

/** Ekran paczek zasobow: przeciaganie paczek myszka. */
@Mixin(PackSelectionScreen.class)
public abstract class PackDragMixin {
    @Shadow
    private TransferableSelectionList selectedPackList;

    @Shadow
    private TransferableSelectionList availablePackList;

    @Inject(method = "tick", at = @At("TAIL"))
    private void nenko$drag(CallbackInfo ci) {
        PackDrag.tick((PackSelectionScreen) (Object) this, availablePackList, selectedPackList);
    }
}
