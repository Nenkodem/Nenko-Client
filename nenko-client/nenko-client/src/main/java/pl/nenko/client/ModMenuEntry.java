package pl.nenko.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import pl.nenko.client.gui.ClickGuiScreen;

/** Mod Menu: przycisk konfiguracji Nenko Client otwiera menu z modulami. */
public class ModMenuEntry implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ClickGuiScreen::new;
    }
}
