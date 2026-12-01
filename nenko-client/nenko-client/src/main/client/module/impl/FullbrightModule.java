package pl.nenko.client.module.impl;

import net.minecraft.world.item.Items;
import pl.nenko.client.module.Module;

/** Maksymalna jasnosc (gamma), widac w ciemnosci. */
public class FullbrightModule extends Module {
    private static final double FULLBRIGHT_GAMMA = 15.0;

    private double savedGamma = 1.0;

    public FullbrightModule() {
        super("fullbright", "Jasność", Items.TORCH, false);
    }

    @Override
    public void onEnable() {
        double current = mc.options.gamma().get();
        if (current < FULLBRIGHT_GAMMA) {
            savedGamma = current;
        }
        mc.options.gamma().set(FULLBRIGHT_GAMMA);
    }

    @Override
    public void onTick() {
        // pilnuje, zeby ustawienia gry nie nadpisaly wartosci
        if (mc.options.gamma().get() != FULLBRIGHT_GAMMA) {
            mc.options.gamma().set(FULLBRIGHT_GAMMA);
        }
    }

    @Override
    public void onDisable() {
        mc.options.gamma().set(savedGamma);
    }
}
