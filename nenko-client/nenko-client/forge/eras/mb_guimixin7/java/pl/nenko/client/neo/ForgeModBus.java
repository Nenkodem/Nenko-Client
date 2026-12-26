package pl.nenko.client.neo;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;

/** Klawisze. HUD rysuje mixin (Forge 56 i 57 nie maja AddGuiOverlayLayersEvent). Start moda jest tutaj: na watku gry, tuz przed rejestracja klawiszy. */
final class ForgeModBus {
    static void register(BusGroup bus) {
        RegisterKeyMappingsEvent.getBus(bus).addListener(e -> {
            NenkoForge.start();
            KeyBindingHelper.REGISTERED.forEach(e::register);
        });
    }
}
