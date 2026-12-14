package pl.nenko.client.gui;

import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;

/** Zwykle menu i pauza Minecrafta zostaja nietkniete; dokladamy tylko zwykly (minecraftowy) przycisk przelaczajacy na menu Nenko. */
public final class TitleMenu {
    /** Przycisk Replay dodawany przez TitleScreenMixin (nieuzywane do chowania, zostaje dla zgodnosci). */
    public static AbstractWidget replayButton;

    private TitleMenu() {
    }

    public static void attachTitle(Screen screen) {
        addToggle(screen, () -> {
            ClientSettings.nenkoMenu = true;
            NenkoConfig.save(NenkoClient.MODULES);
            Minecraft.getInstance().setScreen(new NenkoMainMenu());
        });
    }

    public static void attachPause(Screen screen) {
        addToggle(screen, () -> {
            ClientSettings.nenkoPause = true;
            NenkoConfig.save(NenkoClient.MODULES);
            Minecraft.getInstance().setScreen(new NenkoPauseMenu());
        });
    }

    private static void addToggle(Screen screen, Runnable action) {
        Minecraft mc = Minecraft.getInstance();
        String label = Lang.t("Nenko menu");
        int w = Math.max(100, mc.font.width(label) + 20);
        Button button = Button.builder(Component.literal(label), b -> action.run())
                .bounds((screen.width - w) / 2, screen.height - 24, w, 20).build();
        Screens.getButtons(screen).add(button);
    }
}
