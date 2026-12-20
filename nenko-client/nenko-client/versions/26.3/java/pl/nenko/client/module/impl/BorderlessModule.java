package pl.nenko.client.module.impl;

import pl.nenko.client.module.Module;

/**
 * Borderless Fullscreen: w Minecrafcie 26.3+ pelny ekran jest juz bezramkowy (SDL), wiec ten modul niczego nie zmienia.
 */
public class BorderlessModule extends Module {
    public BorderlessModule() {
        super("borderless", "Borderless Fullscreen", false);
    }
}
