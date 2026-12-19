package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.FilterBox;

import java.util.function.Predicate;

/** Przywraca filtr znakow pola tekstowego: wpis niezgodny z filtrem jest cofany. */
@Mixin(EditBox.class)
public abstract class EditBoxFilterMixin implements FilterBox {
    @Shadow
    private String value;

    @Shadow
    public abstract void setValue(String value);

    @Unique
    private Predicate<String> nenko$filter;
    @Unique
    private String nenko$before;
    @Unique
    private boolean nenko$reverting;

    @Override
    public void nenko$setFilter(Predicate<String> filter) {
        this.nenko$filter = filter;
    }

    @Inject(method = "insertText", at = @At("HEAD"), require = 0)
    private void nenko$remember(String text, CallbackInfo ci) {
        nenko$before = this.value;
    }

    @Inject(method = "insertText", at = @At("TAIL"), require = 0)
    private void nenko$check(String text, CallbackInfo ci) {
        if (nenko$filter != null && !nenko$reverting && nenko$before != null && !nenko$filter.test(this.value)) {
            nenko$reverting = true;
            try {
                setValue(nenko$before);
            } finally {
                nenko$reverting = false;
            }
        }
    }

    @Inject(method = "setValue", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$checkSet(String text, CallbackInfo ci) {
        if (nenko$filter != null && !nenko$reverting && !nenko$filter.test(text)) {
            ci.cancel();
        }
    }
}
