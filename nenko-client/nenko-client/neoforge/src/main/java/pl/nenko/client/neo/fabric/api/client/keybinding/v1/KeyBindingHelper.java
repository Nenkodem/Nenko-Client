package pl.nenko.client.neo.fabric.api.client.keybinding.v1;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;

public final class KeyBindingHelper {
    /** Klawisze widoczne w Controls; NenkoNeoForge dodaje je w RegisterKeyMappingsEvent. */
    public static final List<KeyMapping> REGISTERED = new ArrayList<>();

    public static KeyMapping registerKeyBinding(KeyMapping mapping) {
        REGISTERED.add(mapping);
        return mapping;
    }

    public static InputConstants.Key getBoundKeyOf(KeyMapping mapping) {
        return mapping.getKey();
    }
}
