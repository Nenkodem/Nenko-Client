package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.gui.NenkoMainMenu;
import pl.nenko.client.gui.NenkoPauseMenu;

/** Wlasne menu glowne: zwykly TitleScreen (nie jego podklasy z innych modow) zastepujemy ekranem Nenko. */
@Mixin(net.minecraft.client.gui.Gui.class)
public abstract class MinecraftScreenSwapMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true, require = 0)
    private Screen nenko$mainMenu(Screen screen) {
        if (screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>
                && pl.nenko.client.ReplayPlayer.awayFromRecorder()) {
            return null;
        }
        // Esc w menu Minecrafta daje setScreen(null); poza swiatem gra sama tworzy wtedy TitleScreen juz po tym miejscu
        if (screen == null && ClientSettings.nenkoMenu && Minecraft.getInstance().level == null) {
            return new NenkoMainMenu();
        }
        if (screen != null && screen.getClass() == TitleScreen.class && ClientSettings.nenkoMenu) {
            return new NenkoMainMenu();
        }
        if (screen != null && screen.getClass() == PauseScreen.class && ClientSettings.nenkoPause
                && Minecraft.getInstance().level != null) {
            return new NenkoPauseMenu();
        }
        return screen;
    }
}
