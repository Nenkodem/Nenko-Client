package pl.nenko.client.module.impl;

import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.NumberSetting;

import java.util.function.IntSupplier;

/** Ping: opcjonalnie kolorowany od zielonego do czerwonego, im wyzszy ping. */
public class PingWidget extends TextWidget {
    /** O ile ms powyzej progu kolor dochodzi do czerwonego. */
    private static final int RANGE_MS = 150;

    private final IntSupplier ping;
    private final BoolSetting colored;
    private final NumberSetting threshold;

    public PingWidget(int x, int y, IntSupplier ping) {
        super("ping", "Ping", false, x, y, () -> ping.getAsInt() + " " + pl.nenko.client.Lang.tr("hud.ms"));
        this.ping = ping;
        colored = addSetting(new BoolSetting("colored", "Color by ping", false));
        threshold = addSetting(new NumberSetting("threshold", "Starts turning red at (ms)", 10, 500, 80));
        threshold.setVisibleWhen(colored::get);
        withTemplate("000 " + pl.nenko.client.Lang.tr("hud.ms"));
    }

    @Override
    protected int getTextColor() {
        if (!colored.get()) {
            return super.getTextColor();
        }
        return gradient((ping.getAsInt() - threshold.get()) / (float) RANGE_MS);
    }
}
