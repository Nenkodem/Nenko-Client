package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import pl.nenko.client.gui.ClickGuiScreen;
import pl.nenko.client.gui.HudEditorScreen;
import pl.nenko.client.module.ModuleManager;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import pl.nenko.client.module.impl.ZoomModule;

public class NenkoClient implements ClientModInitializer {
    public static final String MOD_ID = "nenkoclient";
    public static final Logger LOGGER = LoggerFactory.getLogger("Nenko Client");

    public static ModuleManager MODULES;
    public static KeyMapping OPEN_GUI_KEY;
    public static KeyMapping ZOOM_KEY;
    public static KeyMapping FREELOOK_KEY;
    public static KeyMapping WAYPOINT_KEY;
    public static KeyMapping WAYPOINT_ADD_KEY;
    public static KeyMapping REPLAY_SAVE_KEY;
    public static KeyMapping REPLAY_MARK_KEY;

    @Override
    public void onInitializeClient() {
        MODULES = new ModuleManager();
        Profiles.captureDefaults(MODULES);
        NenkoConfig.load(MODULES);
        Profiles.load();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));

        OPEN_GUI_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.open_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ZOOM_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.zoom", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, category));
        FREELOOK_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.freelook", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, category));

        // domyslnie bez klawisza, zeby nie kolidowal z innymi - ustawia sie go w Controls albo w ustawieniach funkcji
        WAYPOINT_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.waypoints", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));
        WAYPOINT_ADD_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.waypoint_add", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

        REPLAY_SAVE_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.replay_save", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

        REPLAY_MARK_KEY = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nenkoclient.replay_mark", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register(
                    (s, graphics, mouseX, mouseY, tickDelta) -> pl.nenko.client.replay.ReplayPlayer.renderStatus(graphics));
            if (screen instanceof net.minecraft.client.gui.screens.PauseScreen
                    || screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
                net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register(
                        (s, graphics, mouseX, mouseY, tickDelta) -> pl.nenko.client.replay.ReplayPauseUi.draw(graphics));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (WAYPOINT_KEY.consumeClick()) {
                if (pl.nenko.client.module.impl.WaypointModule.active() && client.screen == null && client.player != null) {
                    client.setScreen(new pl.nenko.client.gui.WaypointScreen(false));
                }
            }
            while (OPEN_GUI_KEY.consumeClick()) {
                client.setScreen(new ClickGuiScreen());
            }
            NenkoNet.tick(client);
            pl.nenko.client.replay.ReplayRecorder.tick(client);
            pl.nenko.client.replay.ReplayPlayer.tick(client);
            if (client.player != null) {
                MODULES.tick();
            }
        });

        // podswietlanie blokow waypointow w swiecie (z testem glebi)
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
            pl.nenko.client.module.impl.WaypointModule waypoints = pl.nenko.client.module.impl.WaypointModule.get();
            if (waypoints != null) {
                waypoints.renderBlocks(context.matrices(), context.consumers(),
                        context.worldState().cameraRenderState.pos);
            }
        });

        HudElementRegistry.attachElementBefore(
                VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(MOD_ID, "hud"),
                (graphics, deltaTracker) -> {
                    Minecraft mc = Minecraft.getInstance();
                    // w edytorze HUD elementy rysuje sam edytor
                    if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditorScreen) {
                        return;
                    }
                    MODULES.renderHud(graphics);
                    Toasts.render(graphics);
                    pl.nenko.client.replay.ReplayRecorder.renderHud(graphics);
                    pl.nenko.client.replay.ReplayPlayer.renderHud(graphics);
                });

        LOGGER.info("Nenko Client zaladowany!");
    }
}
