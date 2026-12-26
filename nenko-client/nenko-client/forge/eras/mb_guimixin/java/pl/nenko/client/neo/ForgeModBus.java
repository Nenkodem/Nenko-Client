package pl.nenko.client.neo;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;

/** Klawisze. HUD rysuje mixin (ForgeHudMixin): Forge 51 (1.21) nie ma AddGuiOverlayLayersEvent. */
final class ForgeModBus {
    static void register(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> {
            NenkoForge.start();
            KeyBindingHelper.REGISTERED.forEach(e::register);
        });
    }
}
