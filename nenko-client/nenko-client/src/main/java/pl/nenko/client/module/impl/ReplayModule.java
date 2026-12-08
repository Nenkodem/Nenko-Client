package pl.nenko.client.module.impl;

import pl.nenko.client.NenkoClient;
import pl.nenko.client.Toasts;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.replay.ReplayRecorder;

/**
 * Replay: gdy wlaczony, nagrywa wszystko od wejscia na serwer (pakiety), a bind zapisuje klip
 * z ostatnich 30 s / 1 / 2 / 3 / 5 min; osobny klawisz startuje i konczy nagranie (pytanie o nazwe / zapis / usuniecie).
 */
public class ReplayModule extends Module {
    private static ReplayModule instance;

    private final ChoiceSetting length;
    private final ChoiceSetting start;
    private final ChoiceSetting leave;

    public ReplayModule() {
        super("replay", "Replay", false);
        instance = this;
        addSetting(new KeySetting("markkey", "Start/stop recording key", () -> NenkoClient.REPLAY_MARK_KEY));
        start = addSetting(new ChoiceSetting("start", "Recording start",
                new int[]{0, 1}, new String[]{"Manual (key)", "Automatic on join"}, 0));
        leave = addSetting(new ChoiceSetting("leave", "When recording ends",
                new int[]{0, 1, 2}, new String[]{"Ask what to do", "Save automatically", "Discard"}, 0));
        addSetting(new KeySetting("key", "Save clip key", () -> NenkoClient.REPLAY_SAVE_KEY));
        length = addSetting(new ChoiceSetting("length", "Clip length",
                new int[]{30, 60, 120, 180, 300},
                new String[]{"30 seconds", "1 minute", "2 minutes", "3 minutes", "5 minutes"}, 1));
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
        while (NenkoClient.REPLAY_MARK_KEY.consumeClick()) {
            if (mc.screen == null) {
                ReplayRecorder.toggleRecording();
            }
        }
        while (NenkoClient.REPLAY_SAVE_KEY.consumeClick()) {
            if (mc.screen == null) {
                ReplayRecorder.saveClip(length.get());
            }
        }
    }
}
