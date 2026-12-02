package pl.nenko.client.module;

import net.minecraft.client.KeyMapping;

import java.util.function.Supplier;

/**
 * Ustawienie klawisza (bind). Zapisem zajmuje sie sam Minecraft (options.txt),
 * dlatego trzymamy tylko odwolanie do KeyMapping. Supplier, bo klawisze powstaja po modulach.
 */
public class KeySetting extends Setting {
    private final Supplier<KeyMapping> key;

    public KeySetting(String id, String label, Supplier<KeyMapping> key) {
        super(id, label);
        this.key = key;
    }

    public KeyMapping getKey() {
        return key.get();
    }

    /** Nazwa aktualnego klawisza, np. "C" albo "Left Alt". */
    public String getKeyName() {
        return key.get().getTranslatedKeyMessage().getString();
    }
}
