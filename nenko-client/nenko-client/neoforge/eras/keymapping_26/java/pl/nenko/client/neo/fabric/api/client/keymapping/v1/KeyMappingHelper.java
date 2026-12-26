package pl.nenko.client.neo.fabric.api.client.keymapping.v1;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import pl.nenko.client.neo.fabric.api.client.keybinding.v1.KeyBindingHelper;

/** Nazwa z Fabric API dla 26.x. */
public final class KeyMappingHelper {
    public static KeyMapping registerKeyMapping(KeyMapping mapping) {
        return KeyBindingHelper.registerKeyBinding(mapping);
    }

    public static InputConstants.Key getBoundKeyOf(KeyMapping mapping) {
        return mapping.getKey();
    }
}
