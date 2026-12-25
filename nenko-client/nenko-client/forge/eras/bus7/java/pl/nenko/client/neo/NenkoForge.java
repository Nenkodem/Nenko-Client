package pl.nenko.client.neo;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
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

    public NenkoForge(FMLJavaModLoadingContext context) {
        ForgeModBus.register(context.getModBusGroup());
        events(context);
    }

    static void start() {
        if (!started) {
            started = true;
            new NenkoClient().onInitializeClient();
        }
    }

    private static void events(FMLJavaModLoadingContext context) {
        ForgeConfigScreen.register(context);
        ForgeWorld.register();
        TickEvent.ClientTickEvent.Pre.BUS.addListener(e -> {
            ClientTickEvents.START_CLIENT_TICK.listeners().forEach(l -> l.tick(Minecraft.getInstance()));
        });
        TickEvent.ClientTickEvent.Post.BUS.addListener(e -> {
            ClientTickEvents.END_CLIENT_TICK.listeners().forEach(l -> l.tick(Minecraft.getInstance()));
        });
        ScreenEvent.Init.Pre.BUS.addListener(e -> {
            ScreenEvents.beforeInit(e.getScreen());
        });
        ScreenEvent.Init.Post.BUS.addListener(e -> {
            Minecraft mc = Minecraft.getInstance();
            ScreenEvents.AFTER_INIT.listeners().forEach(
                    l -> l.afterInit(mc, e.getScreen(), e.getScreen().width, e.getScreen().height));
        });
        ForgeScreenRender.register();
        ScreenEvent.Closing.BUS.addListener(e -> {
            ScreenEvents.fireRemove(e.getScreen());
        });
        ItemTooltipEvent.BUS.addListener(e -> {
            pl.nenko.client.neo.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.listeners()
                    .forEach(l -> l.getTooltip(e.getItemStack(), null, e.getFlags(), e.getToolTip()));
        });
        AttackEntityEvent.BUS.addListener(e -> {
            AttackEntityCallback.EVENT.listeners().forEach(l -> l.interact(e.getEntity(), e.getEntity().level(),
                    InteractionHand.MAIN_HAND, e.getTarget(), null));
        });
        ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(e -> {
            Minecraft mc = Minecraft.getInstance();
            ClientPlayConnectionEvents.JOIN.listeners().forEach(l -> l.onJoin(mc.getConnection(), null, mc));
        });
        ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(e -> {
            Minecraft mc = Minecraft.getInstance();
            ClientPlayConnectionEvents.DISCONNECT.listeners().forEach(l -> l.onDisconnect(mc.getConnection(), mc));
        });
    }
}
