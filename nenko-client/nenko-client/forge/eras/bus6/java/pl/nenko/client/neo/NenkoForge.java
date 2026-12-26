package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.neo.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;
import pl.nenko.client.neo.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import pl.nenko.client.neo.fabric.api.client.screen.v1.ScreenEvents;
import pl.nenko.client.neo.fabric.api.event.player.AttackEntityCallback;

/** Punkt wejscia na Forge: ten sam kod co na Fabric, zdarzenia Forge podlaczone do zamiennikow. */
@Mod(NenkoClient.MOD_ID)
public final class NenkoForge {
    private static boolean started;

    public NenkoForge() {
        ForgeModBus.register(FMLJavaModLoadingContext.get().getModEventBus());
        events();
    }

    static void start() {
        if (!started) {
            started = true;
            new NenkoClient().onInitializeClient();
        }
    }

    private static void events() {
        ForgeConfigScreen.register();
        ForgeWorld.register();
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
            var event = e.phase == TickEvent.Phase.START ? ClientTickEvents.START_CLIENT_TICK : ClientTickEvents.END_CLIENT_TICK;
            event.listeners().forEach(l -> l.tick(Minecraft.getInstance()));
        });
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Pre e) -> {
            ScreenEvents.beforeInit(e.getScreen());
        });
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> {
            Minecraft mc = Minecraft.getInstance();
            ScreenEvents.AFTER_INIT.listeners().forEach(
                    l -> l.afterInit(mc, e.getScreen(), e.getScreen().width, e.getScreen().height));
        });
        ForgeScreenRender.register();
        MinecraftForge.EVENT_BUS.addListener((ScreenEvent.Closing e) -> {
            ScreenEvents.fireRemove(e.getScreen());
        });
        MinecraftForge.EVENT_BUS.addListener((ItemTooltipEvent e) -> {
            pl.nenko.client.neo.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.listeners()
                    .forEach(l -> l.getTooltip(e.getItemStack(), null, e.getFlags(), e.getToolTip()));
        });
        MinecraftForge.EVENT_BUS.addListener((AttackEntityEvent e) -> {
            AttackEntityCallback.EVENT.listeners().forEach(l -> l.interact(e.getEntity(), e.getEntity().level(),
                    InteractionHand.MAIN_HAND, e.getTarget(), null));
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn e) -> {
            Minecraft mc = Minecraft.getInstance();
            ClientPlayConnectionEvents.JOIN.listeners().forEach(l -> l.onJoin(mc.getConnection(), null, mc));
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            Minecraft mc = Minecraft.getInstance();
            ClientPlayConnectionEvents.DISCONNECT.listeners().forEach(l -> l.onDisconnect(mc.getConnection(), mc));
        });
    }
}
