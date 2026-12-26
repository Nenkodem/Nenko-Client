package pl.nenko.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.ObjectSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.RowAnim;

/** Plynne przesuwanie wierszy podczas przeciagania (patrz RowAnim). */
@Mixin(AbstractSelectionList.class)
public abstract class ListDragAnimMixin {
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void nenko$rowBegin(GuiGraphics graphics, int mouseX, int mouseY, float delta, @Coerce Object entry, CallbackInfo ci) {
        ObjectSelectionList.Entry<?> row = entry instanceof ObjectSelectionList.Entry<?> e ? e : null;
        if (row != null && !RowAnim.begin(graphics, row, row.getX(), row.getY(), row.getWidth(), row.getHeight(), mouseY,
                () -> row.renderContent(graphics, mouseX, mouseY, false, delta))) {
            ci.cancel();
        }
    }

    @Inject(method = "renderItem", at = @At("RETURN"))
    private void nenko$rowEnd(GuiGraphics graphics, int mouseX, int mouseY, float delta, @Coerce Object entry, CallbackInfo ci) {
        RowAnim.end(graphics);
    }

    @Inject(method = "renderListItems", at = @At("TAIL"))
    private void nenko$rowFlush(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        RowAnim.flush(graphics);
    }
}
