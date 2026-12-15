package pl.nenko.client.module.impl;

import net.minecraft.client.CameraType;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.Module;

/** Nametag: wlasny nametag nad glowa w widoku z zewnatrz (F5) oraz ikona Nenko Client przed nickiem. */
public class NametagModule extends Module {
    private static NametagModule instance;

    private final BoolSetting own;
    private final BoolSetting badge;

    public NametagModule() {
        super("nametag", "Nametag", true);
        instance = this;
        own = addSetting(new BoolSetting("own", "Own nametag", true));
        badge = addSetting(new BoolSetting("badge", "Icon before nickname", true));
    }

    /** Czy nametag gracza ma byc teraz widoczny (uzywane przez mixin renderera). */
    public static boolean shouldShowOwn() {
        return instance != null
                && instance.isEnabled()
                && instance.own.get()
                && mc.options.getCameraType() != CameraType.FIRST_PERSON
                && (mc.player == null || !hasServerNametag(mc.player));
    }

    /**
     * Wiele serwerow dokleja graczowi wlasny nametag jako osobny byt (armor stand z widoczna nazwa albo
     * text display). Wtedy nie rysujemy drugiego - zamiast tego ikona Nenko trafia do nametagu serwera.
     */
    public static boolean hasServerNametag(net.minecraft.world.entity.Entity player) {
        for (net.minecraft.world.entity.Entity passenger : player.getPassengers()) {
            if (isServerTag(passenger)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isServerTag(net.minecraft.world.entity.Entity entity) {
        return (entity instanceof net.minecraft.world.entity.decoration.ArmorStand && entity.hasCustomName()
                && entity.isCustomNameVisible())
                || entity instanceof net.minecraft.world.entity.Display.TextDisplay;
    }

    /** Czy pokazywac ikone Nenko Client przed nickiem graczy, ktorzy tez uzywaja clienta. */
    public static boolean badgeEnabled() {
        return instance == null || (instance.isEnabled() && instance.badge.get());
    }
}
