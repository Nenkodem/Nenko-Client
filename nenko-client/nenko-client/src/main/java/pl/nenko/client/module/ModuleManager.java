package pl.nenko.client.module;

import net.minecraft.client.gui.GuiGraphics;
import pl.nenko.client.module.impl.FullbrightModule;
import pl.nenko.client.module.impl.HudInfoModule;
import pl.nenko.client.module.impl.KeystrokesModule;
import pl.nenko.client.module.impl.ZoomModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public ModuleManager() {
        modules.add(new HudInfoModule());
        modules.add(new KeystrokesModule());
        modules.add(new ZoomModule());
        modules.add(new FullbrightModule());
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public void tick() {
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onTick();
            }
        }
    }

    public void renderHud(GuiGraphics graphics) {
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onHud(graphics);
            }
        }
    }
}
