package pl.nenko.client.neo;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.ConfigScreenHandler;
import net.neoforged.fml.ModLoadingContext;
import pl.nenko.client.gui.ClickGuiScreen;

final class NeoConfigScreen {
    static void register(ModContainer container) {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ClickGuiScreen(parent)));
    }
}
