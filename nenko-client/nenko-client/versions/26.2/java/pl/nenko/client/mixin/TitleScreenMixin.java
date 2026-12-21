package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.gui.ReplaysScreen;
import pl.nenko.client.gui.ReplayPauseUi;

/** Menu glowne: kwadratowy przycisk z lista nagran Replay (stad mozna je odtwarzac). */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void nenko$replayButton(CallbackInfo ci) {
        // Zapas: gdy ekran glowny wraca inna droga niz Gui.setScreen, podmieniamy go na menu Nenko tutaj.
        if (((Object) this).getClass() == TitleScreen.class && pl.nenko.client.ClientSettings.nenkoMenu) {
            net.minecraft.client.Minecraft mcc = net.minecraft.client.Minecraft.getInstance();
            Screen me = (Screen) (Object) this;
            mcc.execute(() -> {
                if (mcc.gui.screen() == me) {
                    mcc.gui.setScreen(new pl.nenko.client.gui.NenkoMainMenu());
                }
            });
            return;
        }
        ReplayPauseUi.clear();
        pl.nenko.client.gui.TitleMenu.replayButton = null;
        if (!pl.nenko.client.module.impl.ReplayModule.active()) {
            return;
        }
        Button anchor = null;
        for (var child : this.children()) {
            if (child instanceof Button b && (anchor == null || b.getY() < anchor.getY())) {
                anchor = b;
            }
        }
        int x = anchor != null ? anchor.getX() + anchor.getWidth() + 4 : this.width / 2 + 106;
        int y = anchor != null ? anchor.getY() : this.height / 4 + 48;
        pl.nenko.client.gui.TitleMenu.replayButton = this.addRenderableWidget(ReplayPauseUi.make(x, y, "list", "Saved replays",
                () -> this.minecraft.gui.setScreen(new ReplaysScreen(this)), true));
    }
}
