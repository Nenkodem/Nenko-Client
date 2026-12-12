package pl.nenko.client.module.impl;

import pl.nenko.client.NenkoClient;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.NumberSetting;

/** Zamiast wpisu na czacie po F2 pokazuje miniaturke w rogu; mozna ja otworzyc, narysowac cos i wyslac znajomym. */
public class ScreenshotModule extends Module {
    private static ScreenshotModule instance;
    private final NumberSetting time;

    public ScreenshotModule() {
        super("screenshots", "Screenshot Manager", false);
        time = addSetting(new NumberSetting("shot_time", "Popup time (s)", 2, 30, 8));
        addSetting(new KeySetting("shot_key", "Editor key", () -> NenkoClient.SCREENSHOT_KEY));
        instance = this;
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    public static int seconds() {
        return instance == null ? 8 : instance.time.get();
    }
}
