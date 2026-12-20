package pl.nenko.client.module.impl;

import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Toasts;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.Setting;
import pl.nenko.client.ReplayPlayer;
import pl.nenko.client.ReplayRecorder;

/**
 * Replay: nagrywa pakiety serwera od wejscia na serwer (jak ReplayMod / Flashback).
 * Nagrywaniem steruje sie z menu pauzy (start, pauza, zakoncz, usun); opcjonalnie tez klawiszami.
 * Klawisze pokazuja sie w ustawieniach dopiero po wlaczeniu odpowiedniej opcji.
 */
public class ReplayModule extends Module {
    private static ReplayModule instance;

    private final ChoiceSetting start;
    private final ChoiceSetting leave;
    private final BoolSetting recordKeyOn;
    private final BoolSetting instantOn;
    private final ChoiceSetting length;

    public ReplayModule() {
        super("replay", "Replay", false);
        instance = this;

        start = addSetting(new ChoiceSetting("start", "Start recording",
                new int[]{0, 1}, new String[]{"Manually", "On join"}, 0));
        leave = addSetting(new ChoiceSetting("leavemode", "When it ends",
                new int[]{0, 1, 2}, new String[]{"Ask", "Save", "Discard"}, 0));

        recordKeyOn = addSetting(new BoolSetting("recordkeyon", "Start/stop key", false));
        Setting recordKey = addSetting(new KeySetting("markkey", "Key", () -> NenkoClient.REPLAY_MARK_KEY));
        recordKey.setVisibleWhen(recordKeyOn::get);

        instantOn = addSetting(new BoolSetting("instanton", "Instant clips", false));
        length = addSetting(new ChoiceSetting("length", "Clip length",
                new int[]{30, 60, 120, 180, 300},
                new String[]{"30 seconds", "1 minute", "2 minutes", "3 minutes", "5 minutes"}, 1));
        length.setVisibleWhen(instantOn::get);
        Setting saveKey = addSetting(new KeySetting("key", "Save clip key", () -> NenkoClient.REPLAY_SAVE_KEY));
        saveKey.setVisibleWhen(instantOn::get);
    }

    /**
     * Wlaczenie modulu na serwerze: nagrywanie wymaga sesji od wejscia, wiec pytamy o ponowne polaczenie.
     * Zwraca true, gdy pokazano pytanie (wtedy wlaczenie nastapi dopiero po potwierdzeniu).
     */
    public static boolean confirmEnable(net.minecraft.client.gui.screens.Screen from) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (instance == null || instance.isEnabled() || mc.level == null || ReplayPlayer.isPlaying()) {
            return false;
        }
        net.minecraft.client.multiplayer.ServerData server = mc.getCurrentServer();
        String levelId = null;
        if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
            try {
                java.nio.file.Path root = mc.getSingleplayerServer()
                        .getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).normalize();
                levelId = root.getFileName().toString();
            } catch (Throwable ignored) {
                levelId = null;
            }
        }
        if (server == null && levelId == null) {
            return false;
        }
        final String world = levelId;
        mc.setScreen(new pl.nenko.client.gui.ConfirmScreen(from, "Enable Replay?",
                world != null ? "Replay must be on before you join. Reopen the world now?"
                        : "Replay must be on before you join. Reconnect now?",
                world != null ? "Reopen" : "Reconnect", () -> {
                    instance.toggle();
                    pl.nenko.client.NenkoConfig.save(NenkoClient.MODULES);
                    if (world != null) {
                        reopenWorld(world);
                    } else {
                        ReconnectModule.rejoin(server);
                    }
                }).onCancel(() -> {
                    // modul zostaje wlaczony, nagrywanie zacznie sie po nastepnym wejsciu
                    instance.toggle();
                    pl.nenko.client.NenkoConfig.save(NenkoClient.MODULES);
                }));
        return true;
    }

    private static String pendingWorld;
    private static int pendingWait;

    /** Wychodzi do menu i wchodzi ponownie do tego samego swiata (po zatrzymaniu serwera). */
    private static void reopenWorld(String levelId) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        pendingWorld = levelId;
        pendingWait = 0;
        mc.disconnect(new net.minecraft.client.gui.screens.TitleScreen(), false);
    }

    /** Wolane co tick: gdy serwer jednoosobowy sie zatrzymal, otwiera swiat ponownie. */
    public static void tickPending(net.minecraft.client.Minecraft mc) {
        if (pendingWorld == null || mc.level != null || mc.getSingleplayerServer() != null) {
            return;
        }
        if (++pendingWait < 10) {
            return;
        }
        String id = pendingWorld;
        pendingWorld = null;
        mc.createWorldOpenFlows().openWorld(id, () -> mc.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    /** Czy nagranie startuje samo po wejsciu na serwer. */
    public static boolean autoStart() {
        return instance != null && instance.start.get() == 1;
    }

    /** 0 = pytaj, 1 = zapisz automatycznie, 2 = usun. */
    public static int leaveMode() {
        return instance == null ? 0 : instance.leave.get();
    }

    @Override
    public void onEnable() {
    }

    @Override
    public void onDisable() {
        ReplayRecorder.stop();
    }

    @Override
    public void onTick() {
        while (NenkoClient.REPLAY_MARK_KEY.consumeClick()) {
            if (recordKeyOn.get() && mc.screen == null) {
                ReplayRecorder.toggleRecording();
            }
        }
        while (NenkoClient.REPLAY_SAVE_KEY.consumeClick()) {
            if (instantOn.get() && mc.screen == null) {
                ReplayRecorder.saveClip(length.get());
            }
        }
    }
}
