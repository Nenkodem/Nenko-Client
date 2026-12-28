package pl.nenko.client.gui;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.PlayerSkin;
import pl.nenko.client.CapeManager;

/**
 * Skin zalogowanego konta dla podgladu w kosmetykach (dziala bez swiata).
 * Wszystko wyszukiwane wg typow (w grze nazwy sa zamienione).
 */
public final class SkinPreview {
    private SkinPreview() {
    }

    private static volatile PlayerSkin loaded;
    private static boolean requested;

    /** Prosi SkinManager o pelny skin gracza (asynchronicznie), wszystko wg typow. */
    private static void request() {
        requested = true;
        try {
            Minecraft mc = Minecraft.getInstance();
            GameProfile profile = mc.getGameProfile();
            Object manager = mc.getSkinManager();
            for (Method m : manager.getClass().getMethods()) {
                if (m.getParameterCount() != 1 || m.getReturnType() != java.util.concurrent.CompletableFuture.class) {
                    continue;
                }
                Object arg = argFor(m.getParameterTypes()[0], profile);
                if (arg == null) {
                    continue;
                }
                try {
                    Object r = m.invoke(manager, arg);
                    ((java.util.concurrent.CompletableFuture<?>) r).thenAccept(v -> {
                        Object o = v instanceof java.util.Optional<?> opt ? opt.orElse(null) : v;
                        if (o instanceof PlayerSkin ps) {
                            loaded = ps;
                        }
                    });
                    return;
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static Object argFor(Class<?> type, GameProfile profile) throws Exception {
        if (type.isInstance(profile)) {
            return profile;
        }
        for (Method m : type.getMethods()) {
            if (Modifier.isStatic(m.getModifiers()) && m.getParameterCount() == 1 && m.getReturnType() == type
                    && m.getParameterTypes()[0].isInstance(profile)) {
                return m.invoke(null, profile);
            }
        }
        for (Constructor<?> c : type.getConstructors()) {
            if (c.getParameterCount() == 1 && c.getParameterTypes()[0].isInstance(profile)) {
                return c.newInstance(profile);
            }
        }
        return null;
    }

    private static PlayerSkin skin() {
        Minecraft mc = Minecraft.getInstance();
        UUID id = mc.getUser().getProfileId();
        if (!requested) {
            request();
        }
        PlayerSkin base = loaded;
        if (base == null) {
            try {
                GameProfile profile = mc.getGameProfile();
                Object manager = mc.getSkinManager();
                for (Method m : manager.getClass().getMethods()) {
                    if (m.getParameterCount() == 1 && m.getReturnType() == PlayerSkin.class) {
                        Object arg = argFor(m.getParameterTypes()[0], profile);
                        if (arg != null) {
                            base = (PlayerSkin) m.invoke(manager, arg);
                            break;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        if (base == null) {
            base = net.minecraft.client.resources.DefaultPlayerSkin.get(id);
        }
        CapeManager.previewForce = true;
        try {
            return CapeManager.apply(id, base);
        } finally {
            CapeManager.previewForce = false;
        }
    }

    /** Skin zalogowanego konta (dziala tez bez swiata). */
    static PlayerSkin current() {
        return skin();
    }

}
