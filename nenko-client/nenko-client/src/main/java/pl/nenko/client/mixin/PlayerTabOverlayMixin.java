package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.TabModule;

/** Lista graczy (Tab): liczba ms zamiast ikony zasiegu i glowki graczy, gdy wlaczone w module Tab. */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
    @Inject(method = "renderPingIcon", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$pingText(GuiGraphics graphics, int width, int x, int y, PlayerInfo info, CallbackInfo ci) {
        if (!TabModule.pingEnabled() || info.getLatency() <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        String text = String.valueOf(info.getLatency());
        float scale = 0.65f;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + width - 1 - mc.font.width(text) * scale, y + 1.5f);
        graphics.pose().scale(scale, scale);
        graphics.drawString(mc.font, text, 0, 0, TabModule.pingColor(info.getLatency()));
        graphics.pose().popMatrix();
        ci.cancel();
    }

    /** Vanilla rysuje glowki tylko na serwerach z szyfrowanym polaczeniem (online mode) i lokalnie. */
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/Connection;isEncrypted()Z"), require = 0)
    private boolean nenko$heads(net.minecraft.network.Connection connection) {
        return connection.isEncrypted() || TabModule.addHeads();
    }
}
