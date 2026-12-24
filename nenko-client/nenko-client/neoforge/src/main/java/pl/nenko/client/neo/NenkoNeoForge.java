package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.neo.fabric.api.client.item.v1.ItemTooltipCallback;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;
import pl.nenko.client.neo.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import pl.nenko.client.neo.fabric.api.client.screen.v1.ScreenEvents;
import pl.nenko.client.neo.fabric.api.event.player.AttackEntityCallback;

/** Punkt wejscia na NeoForge: uruchamia ten sam kod co na Fabric i laczy zdarzenia NeoForge z zamiennikami. */
@Mod(value = NenkoClient.MOD_ID, dist = Dist.CLIENT)
public final class NenkoNeoForge {
    private boolean started;

    public NenkoNeoForge(IEventBus modBus, ModContainer container) {
        // start moda na watku gry (konstruktor moda dziala na watku ladowania), tuz przed rejestracja klawiszy
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            start();
            KeyBindingHelper.REGISTERED.forEach(event::register);
        });
        NeoConfigScreen.register(container);
        NeoTicks.register();
        NeoHud.register();
        NeoWorld.register();

        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Pre.class, e -> ScreenEvents.beforeInit(e.getScreen()));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Init.Post.class, e -> {
            Minecraft mc = Minecraft.getInstance();
            ScreenEvents.AFTER_INIT.listeners().forEach(
                    l -> l.afterInit(mc, e.getScreen(), e.getScreen().width, e.getScreen().height));
        });
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Render.Post.class, e -> ScreenEvents.fireRender(e.getScreen(),
                e.getGuiGraphics(), e.getMouseX(), e.getMouseY(), e.getPartialTick()));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.Closing.class, e -> ScreenEvents.fireRemove(e.getScreen()));
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, e -> ItemTooltipCallback.EVENT.listeners()
                .forEach(l -> l.getTooltip(e.getItemStack(), e.getContext(), e.getFlags(), e.getToolTip())));
        NeoForge.EVENT_BUS.addListener(AttackEntityEvent.class, e -> AttackEntityCallback.EVENT.listeners()
                .forEach(l -> l.interact(e.getEntity(), e.getEntity().level(),
                        net.minecraft.world.InteractionHand.MAIN_HAND, e.getTarget(), null)));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, e -> {
            Minecraft mc = Minecraft.getInstance();
            ClientPlayConnectionEvents.JOIN.listeners().forEach(l -> l.onJoin(mc.getConnection(), null, mc));
        });
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> {
            Minecraft mc = Minecraft.getInstance();
            ClientPlayConnectionEvents.DISCONNECT.listeners().forEach(l -> l.onDisconnect(mc.getConnection(), mc));
        });
    }

    private void start() {
        if (!started) {
            started = true;
            new NenkoClient().onInitializeClient();
        }
    }
}
