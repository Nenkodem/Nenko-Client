package pl.nenko.client.module.impl;

import net.minecraft.client.CameraType;
import pl.nenko.client.module.Module;

/** Pokazuje Twoj wlasny nametag nad glowa w widoku z zewnatrz (F5). */
public class NametagModule extends Module {
    private static NametagModule instance;

    public NametagModule() {
        super("nametag", "Own Nametag", true);
        instance = this;
    }

    /** Czy nametag gracza ma byc teraz widoczny (uzywane przez mixin renderera). */
    public static boolean shouldShowOwn() {
        return instance != null
                && instance.isEnabled()
                && mc.options.getCameraType() != CameraType.FIRST_PERSON;
    }
}
