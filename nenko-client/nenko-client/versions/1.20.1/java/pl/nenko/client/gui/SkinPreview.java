package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import pl.nenko.client.compat.PlayerSkin;
import pl.nenko.client.compat.Skins;

/** Skin zalogowanego konta dla podgladu w kosmetykach (dziala bez swiata). */
public final class SkinPreview {
    private static PlayerSkin loaded;
    private static boolean requested;

    private SkinPreview() {
    }

    static PlayerSkin current() {
        Minecraft mc = Minecraft.getInstance();
        if (!requested) {
            requested = true;
            Skins.load(mc, mc.getUser().getGameProfile(), s -> loaded = s);
        }
        return loaded != null ? loaded : Skins.byId(mc.getUser().getGameProfile().getId());
    }
}
