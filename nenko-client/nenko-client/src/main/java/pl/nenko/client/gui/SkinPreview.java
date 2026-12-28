package pl.nenko.client.gui;

import com.mojang.authlib.GameProfile;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.player.PlayerSkin;
import pl.nenko.client.CapeManager;
import pl.nenko.client.NenkoClient;

/**
 * Podglad skina gracza (z peleryna Nenko) w oknie kosmetykow; dziala bez swiata.
 * Uzywa wbudowanego PlayerSkinWidget, wszystko wyszukiwane wg typow (w grze nazwy sa zamienione).
 */
public final class SkinPreview {
    private static AbstractWidget widget;
    private static Field rotY;
    private static boolean failed;
    private static boolean tried;
    private static int wid;
    private static int hei;

    private SkinPreview() {
    }

    public static boolean available() {
        return !failed;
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

    private static float yaw = -5f;

    public static void rotate(float d) {
        yaw += d;
    }

    private static void create(int w, int h) {
        tried = true;
        wid = w;
        hei = h;
        try {
            Minecraft mc = Minecraft.getInstance();
            Supplier<PlayerSkin> supplier = SkinPreview::skin;
            for (Constructor<?> c : net.minecraft.client.gui.components.PlayerSkinWidget.class.getDeclaredConstructors()) {
                Class<?>[] p = c.getParameterTypes();
                if (p.length != 4 || p[0] != int.class || p[1] != int.class || p[3] != Supplier.class) {
                    continue;
                }
                Object models = null;
                for (Method m : Minecraft.class.getMethods()) {
                    if (m.getParameterCount() == 0 && p[2].isAssignableFrom(m.getReturnType())) {
                        models = m.invoke(mc);
                        break;
                    }
                }
                if (models == null) {
                    // starsze wersje: zestaw modeli siedzi w polu renderera encji
                    for (Object holder : new Object[]{mc.getEntityRenderDispatcher(), mc}) {
                        for (Class<?> k = holder.getClass(); k != null && models == null; k = k.getSuperclass()) {
                            for (Field f : k.getDeclaredFields()) {
                                if (!Modifier.isStatic(f.getModifiers()) && p[2].isAssignableFrom(f.getType())) {
                                    f.setAccessible(true);
                                    models = f.get(holder);
                                    if (models != null) {
                                        break;
                                    }
                                }
                            }
                        }
                        if (models != null) {
                            break;
                        }
                    }
                }
                if (models == null) {
                    continue;
                }
                c.setAccessible(true);
                widget = (AbstractWidget) c.newInstance(w, h, models, supplier);
                break;
            }
            if (widget == null) {
                failed = true;
                NenkoClient.LOGGER.warn("Nenko: podglad skina niedostepny (brak pasujacego konstruktora widgetu)");
                return;
            }
            // pola obrotu: pierwsze nie-statyczne, nie-finalne float = X, drugie = Y
            int seen = 0;
            for (Field f : widget.getClass().getDeclaredFields()) {
                if (f.getType() == float.class && !Modifier.isStatic(f.getModifiers()) && !Modifier.isFinal(f.getModifiers())) {
                    seen++;
                    if (seen == 2) {
                        f.setAccessible(true);
                        rotY = f;
                    }
                }
            }
        } catch (Throwable t) {
            failed = true;
            NenkoClient.LOGGER.warn("Nenko: podglad skina niedostepny", t);
        }
    }

    /** Rysuje obracajacy sie model w prostokacie x,y,w,h. */
    public static void draw(GuiGraphics g, int x, int y, int w, int h) {
        if (failed) {
            return;
        }
        if (!tried || widget == null || w != wid || h != hei) {
            create(w, h);
            if (failed) {
                return;
            }
        }
        try {
            if (rotY != null) {
                rotY.setFloat(widget, yaw);
            }
            widget.setX(x);
            widget.setY(y);
            widget.render(g, -1000, -1000, 0f);
            drawCape(g, x, y, w, h);
        } catch (Throwable t) {
            failed = true;
            NenkoClient.LOGGER.warn("Nenko: podglad skina nie dziala", t);
        }
    }

    private static final net.minecraft.resources.Identifier CAPE_TEX =
            net.minecraft.resources.Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko.png");

    /**
     * Widget Minecrafta nie rysuje peleryny, wiec doklejamy plaska: widoczna tylko gdy model stoi tyłem,
     * jej szerokosc zmienia sie z kosinusem kata obrotu (przyblizenie).
     */
    private static void drawCape(GuiGraphics g, int x, int y, int w, int h) {
        double rad = Math.toRadians(yaw);
        double c = Math.cos(rad);
        if (c > 0.12) {
            return;
        }
        float modelH = h * 0.92f;
        float u = modelH / 32f;
        float top = y + h * 0.04f + 8f * u;
        int ch = Math.round(16f * u);
        int cw = Math.max(3, Math.round(10f * u * (float) Math.abs(c)));
        // plaszczyzna peleryny jest ok. 2,6 jednostki za srodkiem ciala, wiec przy obrocie przesuwa sie w bok
        float shift = (float) (-Math.sin(rad)) * 2.6f * u;
        // na starszych wersjach model ma glebie: nakladka musi byc przed nim (tam translate dostaje z = 300)
        g.pose().pushMatrix();
        g.pose().translate(0.0001f, 0f);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, CAPE_TEX,
                Math.round(x + w / 2f + shift - cw / 2f), Math.round(top), 16f, 16f, cw, ch, 160, 256, 1024, 512);
        g.pose().popMatrix();
    }
}
