package pl.nenko.client.module.impl;

import pl.nenko.client.NenkoClient;
import pl.nenko.client.Toasts;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.replay.ReplayRecorder;

/**
 * Replay: gdy wlaczony, nagrywa wszystko od wejscia na serwer (pakiety), a bind zapisuje klip
 * z ostatnich 30 s / 1 / 2 / 3 / 5 min. Etap 1: nagrywanie i zapis klipow (odtwarzanie dojdzie pozniej).
 */
public class ReplayModule extends Module {
    private static ReplayModule instance;

    private final ChoiceSetting length;

    public ReplayModule() {
        super("replay", "Replay", false);
        instance = this;
        addSetting(new KeySetting("key", "Save clip key", () -> NenkoClient.REPLAY_SAVE_KEY));
        length = addSetting(new ChoiceSetting("length", "Clip length",
                new int[]{30, 60, 120, 180, 300},
                new String[]{"30 seconds", "1 minute", "2 minutes", "3 minutes", "5 minutes"}, 1));
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onEnable() {
        if (mc.level != null && !ReplayRecorder.isRecording()) {
            Toasts.push("Replay starts recording on your next server join");
        }
    }

    @Override
    public void onDisable() {
        ReplayRecorder.stop();
    }

    @Override
    public void onTick() {
        while (NenkoClient.REPLAY_SAVE_KEY.consumeClick()) {
            if (mc.screen == null) {
                ReplayRecorder.saveClip(length.get());
            }
        }
    }
}
