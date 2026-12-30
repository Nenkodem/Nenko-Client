package pl.nenko.client.module.impl;

import pl.nenko.client.module.BoolSetting;

import java.util.function.IntSupplier;

/** Ping: opcjonalnie kolorowany: powyzej 40 ms zolty, powyzej 100 pomaranczowy, powyzej 250 czerwony. */
public class PingWidget extends TextWidget {
    private final IntSupplier ping;
    private final BoolSetting colored;

    public PingWidget(int x, int y, IntSupplier ping) {
        super("ping", "Ping", false, x, y, () -> ping.getAsInt() + " " + pl.nenko.client.Lang.tr("hud.ms"));
        this.ping = ping;
        colored = addSetting(new BoolSetting("colored", "Color by ping", false));
        withTemplate("000 " + pl.nenko.client.Lang.tr("hud.ms"));
    }

    @Override
    protected int getTextColor() {
        if (!colored.get()) {
            return super.getTextColor();
        }
        int ms = ping.getAsInt();
        return ms > 40 ? levelColor(ms) : super.getTextColor();
    }

    static int levelColor(int ms) {
        return ms > 250 ? 0xFFFF5555 : ms > 100 ? 0xFFFFAA00 : 0xFFFFFF55;
    }
}
