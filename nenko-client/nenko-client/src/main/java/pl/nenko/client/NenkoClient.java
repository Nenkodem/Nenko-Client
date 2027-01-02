package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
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
    public static KeyMapping REPLAY_CONTROLS_KEY;
    public static KeyMapping CALL_ANSWER_KEY;
    public static KeyMapping CALL_END_KEY;
    public static KeyMapping CALL_PTT_KEY;
    public static KeyMapping FRIENDS_KEY;
    public static KeyMapping EMOTE_KEY;
    public static KeyMapping CONTAINER_LOCK_KEY;

    /** Klawisze funkcji: nie ma ich w Controls Minecrafta, zapisuja sie w configu Nenko. */
    public static final java.util.Map<String, KeyMapping> EXTRA_KEYS = new java.util.LinkedHashMap<>();

    private static KeyMapping own(String name, int key) {
        KeyMapping mapping = Compat.keyMapping(name, key);
        EXTRA_KEYS.put(name, mapping);
        return mapping;
    }

    @Override
    public void onInitializeClient() {
        SettingsShare.importIfNew();
        MODULES = new ModuleManager();
        Profiles.captureDefaults(MODULES);
        NenkoConfig.load(MODULES);
        Profiles.load();

        CONTAINER_LOCK_KEY = own("key.nenkoclient.container_lock", GLFW.GLFW_KEY_LEFT_ALT);
        OPEN_GUI_KEY = KeyBindingHelper.registerKeyBinding(
                Compat.keyMapping("key.nenkoclient.open_gui", GLFW.GLFW_KEY_RIGHT_SHIFT));
        ZOOM_KEY = own("key.nenkoclient.zoom", GLFW.GLFW_KEY_C);
        FREELOOK_KEY = own("key.nenkoclient.freelook", GLFW.GLFW_KEY_LEFT_ALT);

        // domyslnie bez klawisza, zeby nie kolidowal z innymi - ustawia sie go w Controls albo w ustawieniach funkcji
        WAYPOINT_KEY = own("key.nenkoclient.waypoints", GLFW.GLFW_KEY_UNKNOWN);
        WAYPOINT_ADD_KEY = own("key.nenkoclient.waypoint_add", GLFW.GLFW_KEY_UNKNOWN);

        REPLAY_SAVE_KEY = own("key.nenkoclient.replay_save", GLFW.GLFW_KEY_UNKNOWN);

        REPLAY_MARK_KEY = own("key.nenkoclient.replay_mark", GLFW.GLFW_KEY_UNKNOWN);

        REPLAY_CONTROLS_KEY = own("key.nenkoclient.replay_controls", GLFW.GLFW_KEY_R);
        CALL_ANSWER_KEY = own("key.nenkoclient.call_answer", GLFW.GLFW_KEY_V);
        CALL_END_KEY = own("key.nenkoclient.call_end", GLFW.GLFW_KEY_B);
        CALL_PTT_KEY = own("key.nenkoclient.call_ptt", GLFW.GLFW_KEY_CAPS_LOCK);
        FRIENDS_KEY = own("key.nenkoclient.friends", GLFW.GLFW_KEY_J);
        EMOTE_KEY = own("key.nenkoclient.emotes", GLFW.GLFW_KEY_H);
        NenkoConfig.loadKeys();
        SettingsShare.start();
        ClientTickEvents.START_CLIENT_TICK.register(pl.nenko.client.ReplayPlayer::lockInput);

        // Zle zapisane klawisze (np. -1 z poprzedniej wersji w options.txt) wywalaja gre na 26.3+ (SDL: kody 0-511): zerujemy je.
        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            boolean fixed = false;
            for (KeyMapping mapping : EXTRA_KEYS.values()) {
                InputConstants.Key bound = KeyBindingHelper.getBoundKeyOf(mapping);
                if (bound.getType() != InputConstants.Type.MOUSE && !bound.equals(InputConstants.UNKNOWN)
                        && (bound.getValue() < 0 || bound.getValue() >= 512)) {
                    mapping.setKey(InputConstants.UNKNOWN);
                    fixed = true;
                }
            }
            if (fixed) {
                KeyMapping.resetMapping();
            }
        });

        // Wlasciciel: /nenkoglobal <tresc> wysyla wiadomosc do wszystkich online (serwer sprawdza uprawnienia).
        net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            String c = command.trim();
            if (!c.equals("nenkoglobal") && !c.startsWith("nenkoglobal ")) {
                return true;
            }
            String text = c.substring("nenkoglobal".length()).trim();
            if (text.isEmpty()) {
                Toasts.push(Lang.t("Usage: /nenkoglobal <message>"));
            } else {
                NenkoNet.sendGlobal(text, result -> Toasts.push(Lang.t(result.equals("ok") ? "Global message sent"
                        : (result.equals("forbidden") ? "Global message: no permission" : "Global message failed"))));
            }
            return false;
        });

        net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register(
                    (s, graphics, mouseX, mouseY, tickDelta) -> {
                        final int fx = (int) (mouseX / pl.nenko.client.gui.FixedScale.s());
                        final int fy = (int) (mouseY / pl.nenko.client.gui.FixedScale.s());
                        pl.nenko.client.gui.FixedScale.draw(graphics, () -> {
                        pl.nenko.client.ReplayPlayer.renderStatus(graphics);
                        // powiadomienia i okienko rozmowy na wierzchu menu (a nie zamazane pod tlem ekranu)
                        Compat.overlayBegin(graphics);
                        Toasts.render(graphics);
                        pl.nenko.client.gui.CallUi.render(graphics);
                        if (!(s instanceof pl.nenko.client.gui.ShotEditorScreen)) {
                            pl.nenko.client.ScreenshotManager.render(graphics, fx, fy);
                        }
                        Compat.overlayEnd(graphics);
                        });
                        // pasek ladowania takze na ekranach (w menu i przy wchodzeniu na serwer)
                        Compat.overlayBegin(graphics);
                        pl.nenko.client.BackgroundReload.render(graphics);
                        Compat.overlayEnd(graphics);
                    });
            pl.nenko.client.gui.ScaleGuard.onInit(client, screen);
            pl.nenko.client.module.impl.ReconnectModule.onScreen(screen);
            if (screen instanceof net.minecraft.client.gui.screens.DirectJoinServerScreen) {
                pl.nenko.client.gui.ServerPreview.attach(screen);
            }
            if (screen.getClass() == net.minecraft.client.gui.screens.TitleScreen.class) {
                pl.nenko.client.gui.TitleMenu.attachTitle(screen);
            }
            if (screen.getClass() == net.minecraft.client.gui.screens.PauseScreen.class) {
                pl.nenko.client.gui.TitleMenu.attachPause(screen);
            }
            if (screen instanceof net.minecraft.client.gui.screens.PauseScreen
                    || screen instanceof net.minecraft.client.gui.screens.TitleScreen) {
                net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.afterRender(screen).register(
                        (s, graphics, mouseX, mouseY, tickDelta) -> pl.nenko.client.gui.ReplayPauseUi.draw(graphics));
            }
        });

        net.fabricmc.fabric.api.client.networking.v1.ClientLoginConnectionEvents.INIT.register(
                (handler, client) -> pl.nenko.client.module.impl.ReconnectModule.onConnecting(handler));
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register(
                (handler, sender, client) -> {
                    ServerRules.onJoin(client);
                    pl.nenko.client.module.impl.ReconnectModule.onJoin(client);
                });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register(
                (handler, client) -> ServerRules.onLeave(client));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            pl.nenko.client.gui.ScaleGuard.tick(client);
            Emotes.tick(client);
            while (WAYPOINT_KEY.consumeClick()) {
                if (pl.nenko.client.module.impl.WaypointModule.active() && client.screen == null && client.player != null) {
                    client.setScreen(new pl.nenko.client.gui.WaypointScreen(false));
                }
            }
            while (REPLAY_CONTROLS_KEY.consumeClick()) {
                // sterowanie replayem jest zawsze otwarte, klawisz nic juz nie robi
            }
            if (pl.nenko.client.ReplayPlayer.wantsControls(client)) {
                client.setScreen(new pl.nenko.client.gui.ReplayControlsScreen());
            }
            while (OPEN_GUI_KEY.consumeClick()) {
                client.setScreen(new ClickGuiScreen());
            }
            while (FRIENDS_KEY.consumeClick()) {
                if (client.screen == null && client.player != null) {
                    client.setScreen(new pl.nenko.client.gui.FriendsScreen());
                }
            }
            while (EMOTE_KEY.consumeClick()) {
                if (client.screen == null && client.player != null && CapeManager.ownsSelf()) {
                    client.setScreen(new pl.nenko.client.gui.EmoteWheelScreen());
                }
            }
            while (CALL_ANSWER_KEY.consumeClick()) {
                if (!pl.nenko.client.CallManager.silent()) {
                    pl.nenko.client.CallManager.accept();
                }
            }
            while (CALL_END_KEY.consumeClick()) {
                if (pl.nenko.client.CallManager.state() == pl.nenko.client.CallManager.State.INCOMING) {
                    if (!pl.nenko.client.CallManager.silent()) {
                        pl.nenko.client.CallManager.decline();
                    }
                } else {
                    pl.nenko.client.CallManager.end();
                }
            }
            NenkoNet.tick(client);
            pl.nenko.client.CallManager.tick(client);
            pl.nenko.client.module.impl.ReplayModule.tickPending(client);
            pl.nenko.client.ReplayRecorder.tick(client);
            pl.nenko.client.ReplayPlayer.tick(client);
            pl.nenko.client.BackgroundReload.tick(client);
            if (client.player != null) {
                MODULES.tick();
            }
        });

        // podswietlanie blokow waypointow w swiecie (z testem glebi)
        Compat.registerWorldRender((matrices, consumers, camPos) -> {
            pl.nenko.client.module.impl.WaypointModule waypoints = pl.nenko.client.module.impl.WaypointModule.get();
            if (waypoints != null) {
                waypoints.renderBlocks(matrices, consumers, camPos);
            }
        });

        Compat.registerHud(graphics -> {
                Minecraft client = Minecraft.getInstance();
                if (client.player != null && !client.options.hideGui && !(client.screen instanceof HudEditorScreen)) {
                    MODULES.renderVanillaHud(graphics);
                    pl.nenko.client.ReplayPlayer.renderHotbarItems(graphics);
                }
                pl.nenko.client.gui.FixedScale.draw(graphics, () -> {
                    Minecraft mc = Minecraft.getInstance();
                    // w edytorze HUD elementy rysuje sam edytor
                    if (mc.player == null || mc.options.hideGui || mc.screen instanceof HudEditorScreen) {
                        return;
                    }
                    pl.nenko.client.module.impl.CrosshairModule.render(graphics);
                    MODULES.renderHud(graphics);
                    pl.nenko.client.ReplayPlayer.renderHud(graphics);
                });
        });

        // powiadomienia i rozmowa nad wszystkim (czat, napisy, podpisy dzwiekow, lista graczy)
        Compat.registerTopHud(graphics -> {
            pl.nenko.client.BackgroundReload.render(graphics);
            pl.nenko.client.gui.FixedScale.draw(graphics, () -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player == null || mc.options.hideGui || mc.screen != null) {
                        return;
                    }
                    Compat.overlayBegin(graphics);
                    Toasts.render(graphics);
                    pl.nenko.client.ScreenshotManager.render(graphics, -1, -1);
                    pl.nenko.client.gui.CallUi.render(graphics);
                    Compat.overlayEnd(graphics);
                });
        });

        LOGGER.info("Nenko Client zaladowany!");
    }
}
