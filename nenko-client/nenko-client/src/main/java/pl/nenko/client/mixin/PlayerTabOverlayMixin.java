package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.PingWidget;

/** Lista graczy (Tab): liczba ms zamiast ikony zasiegu, gdy wlaczona w module Ping. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$pingText(GuiGraphics graphics, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
        if (!PingWidget.tabEnabled() || info.getLatency() <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        String text = String.valueOf(info.getLatency());
        graphics.drawString(mc.font, text, x + width - 1 - mc.font.width(text), y, PingWidget.tabColor(info.getLatency()));
        ci.cancel();
    }
}
