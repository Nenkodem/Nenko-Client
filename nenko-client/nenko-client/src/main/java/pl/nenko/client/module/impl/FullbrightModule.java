package pl.nenko.client.module.impl;

import pl.nenko.client.module.Module;

/** Maksymalna jasnosc (gamma), widac w ciemnosci. */
public class FullbrightModule extends Module {
    private static final double FULLBRIGHT_GAMMA = 15.0;

    private double savedGamma = 1.0;
    private boolean applied;

    public FullbrightModule() {
        super("fullbright", "Fullbright", true);
    }

    /** Wpisuje wartosc bez walidacji (sluzy do gamma > 1; set() logowalby blad i odrzucal wartosc). */
    private void setGamma(double value) {
        ((pl.nenko.client.mixin.OptionInstanceAccessor) (Object) mc.options.gamma()).nenko$setValue(value);
    }

    private void apply() {
        if (mc.options == null) {
            return; // przy starcie gry opcje jeszcze nie istnieja - zrobi to onTick
        }
        double current = mc.options.gamma().get();
        if (current < FULLBRIGHT_GAMMA) {
            savedGamma = current;
        }
        setGamma(FULLBRIGHT_GAMMA);
        applied = true;
    }

    @Override
    public void onEnable() {
        apply();
    }

    @Override
    public void onTick() {
        if (mc.options == null) {
            return;
        }
        if (!applied) {
            apply();
        } else if (mc.options.gamma().get() != FULLBRIGHT_GAMMA) {
            // pilnuje, zeby ustawienia gry nie nadpisaly wartosci
            setGamma(FULLBRIGHT_GAMMA);
        }
    }

    @Override
    public void onDisable() {
        if (applied && mc.options != null) {
            mc.options.gamma().set(savedGamma);
        }
        applied = false;
    }
}
