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
    private final BoolSetting tab;
    private static PingWidget instance;

    public PingWidget(int x, int y, IntSupplier ping) {
        super("ping", "Ping", false, x, y, () -> ping.getAsInt() + " " + pl.nenko.client.Lang.tr("hud.ms"));
        this.ping = ping;
        instance = this;
        tab = addSetting(new BoolSetting("tab", "Show ping in player list", true));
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

    /** Czy w liscie graczy (Tab) ma byc liczba ms zamiast ikony (dziala tez przy wylaczonym module Ping). */
    public static boolean tabEnabled() {
        return instance != null && instance.tab.get();
    }

    /** Kolor liczby ms w liscie graczy. */
    public static int tabColor(int ms) {
        if (instance == null || !instance.colored.get()) {
            return 0xFFFFFFFF;
        }
        return gradient((ms - instance.threshold.get()) / (float) RANGE_MS);
    }
}
