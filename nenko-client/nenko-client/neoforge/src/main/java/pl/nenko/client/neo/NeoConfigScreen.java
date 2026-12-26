package pl.nenko.client.neo;

import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import pl.nenko.client.gui.ClickGuiScreen;

final class NeoConfigScreen {
    static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new ClickGuiScreen(parent));
    }
}
