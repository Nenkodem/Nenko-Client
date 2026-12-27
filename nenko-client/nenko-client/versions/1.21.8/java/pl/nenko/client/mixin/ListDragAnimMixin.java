package pl.nenko.client.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.RowAnim;

/** Plynne przesuwanie wierszy podczas przeciagania (patrz RowAnim). */
@Mixin(AbstractSelectionList.class)
public abstract class ListDragAnimMixin {
    @Shadow
    protected abstract void renderItem(GuiGraphics graphics, int mouseX, int mouseY, float delta, int index, int left, int top, int width, int height);

    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void nenko$rowBegin(GuiGraphics graphics, int mouseX, int mouseY, float delta, int index, int left, int top, int width, int height, CallbackInfo ci) {
        Object entry = ((AbstractSelectionList<?>) (Object) this).children().get(index);
        if (!RowAnim.begin(graphics, entry, left, top, width, height, mouseY,
                () -> renderItem(graphics, mouseX, mouseY, delta, index, left, top, width, height))) {
            ci.cancel();
        }
    }

    @Inject(method = "renderItem", at = @At("RETURN"))
    private void nenko$rowEnd(GuiGraphics graphics, int mouseX, int mouseY, float delta, int index, int left, int top, int width, int height, CallbackInfo ci) {
        RowAnim.end(graphics);
    }

    // 1.20.1 - 1.20.2: renderList, nowsze: renderListItems (dziala to, ktore istnieje)
    @Inject(method = "renderList", at = @At("TAIL"), require = 0)
    private void nenko$rowFlushOld(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        RowAnim.flush(graphics);
    }

    @Inject(method = "renderListItems", at = @At("TAIL"), require = 0)
    private void nenko$rowFlush(GuiGraphics graphics, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        RowAnim.flush(graphics);
    }
}
