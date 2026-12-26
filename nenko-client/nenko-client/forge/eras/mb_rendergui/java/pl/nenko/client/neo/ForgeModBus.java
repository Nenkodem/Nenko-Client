package pl.nenko.client.neo;

import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;
import pl.nenko.client.neo.fabric.api.client.rendering.v1.HudRenderCallback;

/** Klawisze i HUD. Start moda jest tutaj: na watku gry, tuz przed rejestracja klawiszy. */
final class ForgeModBus {
    static void register(IEventBus bus) {
        bus.addListener((RegisterKeyMappingsEvent e) -> {
            NenkoForge.start();
            KeyBindingHelper.REGISTERED.forEach(e::register);
        });
        MinecraftForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
            HudRenderCallback.EVENT.listeners().forEach(l -> l.onHudRender(e.getGuiGraphics(), e.getPartialTick()));
        });
    }
}
