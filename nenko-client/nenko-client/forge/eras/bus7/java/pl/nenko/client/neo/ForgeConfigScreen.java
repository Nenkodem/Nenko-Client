package pl.nenko.client.neo;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import pl.nenko.client.gui.ClickGuiScreen;

/** Przycisk "Config" na liscie modow otwiera ClickGUI. */
final class ForgeConfigScreen {
    static void register(FMLJavaModLoadingContext context) {
        context.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new ClickGuiScreen(parent)));
    }
}
