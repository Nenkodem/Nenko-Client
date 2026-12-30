package pl.nenko.client.module.impl;

import pl.nenko.client.module.BoolSetting;

import java.util.function.IntSupplier;

/** Ping: opcjonalnie kolorowany: powyzej 40 ms zolty, powyzej 100 pomaranczowy, powyzej 250 czerwony. */
public class PingWidget extends TextWidget {
    private final IntSupplier ping;
    private final BoolSetting colored;
    private final BoolSetting tab;
    private static PingWidget instance;

    public PingWidget(int x, int y, IntSupplier ping) {
        super("ping", "Ping", false, x, y, () -> ping.getAsInt() + " " + pl.nenko.client.Lang.tr("hud.ms"));
        this.ping = ping;
        instance = this;
        tab = addSetting(new BoolSetting("tab", "Show ping in player list", true));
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

    /** Czy w liscie graczy (Tab) ma byc liczba ms zamiast ikony (dziala tez przy wylaczonym module Ping). */
    public static boolean tabEnabled() {
        return instance != null && instance.tab.get();
    }

    /** Kolor liczby ms w liscie graczy. */
    public static int tabColor(int ms) {
        if (instance == null || !instance.colored.get()) {
            return 0xFFFFFFFF;
        }
        return ms > 40 ? levelColor(ms) : 0xFFFFFFFF;
    }

    private static int levelColor(int ms) {
        return ms > 250 ? 0xFFFF5555 : ms > 100 ? 0xFFFFAA00 : 0xFFFFFF55;
    }
}
