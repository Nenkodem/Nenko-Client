package pl.nenko.client.neo;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.hud.HudElementRegistry;

/** Klawisze i HUD. Start moda jest tutaj: na watku gry, tuz przed rejestracja klawiszy. */
final class ForgeModBus {
    static void register(BusGroup bus) {
        RegisterKeyMappingsEvent.getBus(bus).addListener(e -> {
            NenkoForge.start();
            KeyBindingHelper.REGISTERED.forEach(e::register);
        });
        AddGuiOverlayLayersEvent.getBus(bus).addListener(e -> {
            e.getLayeredDraw().add(Identifier.fromNamespaceAndPath("nenkoclient", "hud"), (graphics, delta) -> {
                HudElementRegistry.ELEMENTS.forEach(a -> a.element().render(graphics, delta));
                HudElementRegistry.LAST.forEach(h -> h.render(graphics, delta));
            });
        });
    }
}
