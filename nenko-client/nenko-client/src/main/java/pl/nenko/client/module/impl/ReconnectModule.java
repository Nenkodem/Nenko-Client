package pl.nenko.client.module.impl;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Lang;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.Module;

/**
 * Reconnect: na ekranie rozlaczenia przycisk ponownego polaczenia z ostatnim serwerem oraz (opcjonalnie)
 * automatyczne laczenie po 3, 5, 10, 20, 30 i 60 s. Potem przestaje, az gracz sam kliknie albo wyjdzie.
 */
public class ReconnectModule extends Module {
    private static final int[] DELAYS = {3, 5, 10, 20, 30, 60};
    private static ReconnectModule instance;

    private static ServerData last;
    private static int attempt;
    private static long nextAt;
    private static boolean connecting;

    private final BoolSetting auto;

    public ReconnectModule() {
        super("reconnect", "Reconnect", true);
        instance = this;
        auto = addSetting(new BoolSetting("auto", "Auto reconnect", false));
    }

    /**
     * Wywolywane na poczatku kazdej proby polaczenia (takze nieudanej, np. zla wersja): "ostatnim serwerem" jest ten,
     * z ktorym ostatnio probowalismy sie polaczyc, a nie ten, na ktorym ostatnio udalo sie wejsc.
     */
    public static void onConnecting(Object handshakeHandler) {
        ServerData found = null;
        try {
            // pole z danymi serwera szukamy po typie, bo nazwy pol sa w grze zamienione
            for (Class<?> c = handshakeHandler.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                for (java.lang.reflect.Field f : c.getDeclaredFields()) {
                    if (f.getType() == ServerData.class) {
                        f.setAccessible(true);
                        found = (ServerData) f.get(handshakeHandler);
                    }
                }
            }
        } catch (Throwable ignored) {
            // zostaje poprzedni serwer
            return;
        }
        last = found;
    }

    /** Wywolywane po wejsciu na serwer (zapamietuje serwer, zeruje licznik prob). */
    public static void onJoin(Minecraft client) {
        last = client.getCurrentServer();
        attempt = 0;
        nextAt = 0;
        connecting = false;
    }

    /** Wywolywane przy kazdym otwarciu ekranu (z AFTER_INIT). */
    public static void onScreen(Screen screen) {
        if (instance == null || !instance.isEnabled() || last == null || !(screen instanceof DisconnectedScreen)) {
            return;
        }
        connecting = false;
        Minecraft mc = Minecraft.getInstance();
        String label = Lang.t("Reconnect");
        // przycisk pod najnizszym przyciskiem ekranu ("Back to server list"), taki sam rozmiar
        net.minecraft.client.gui.components.AbstractWidget lowest = null;
        for (var w : Screens.getButtons(screen)) {
            if (w instanceof Button && (lowest == null || w.getY() > lowest.getY())) {
                lowest = (net.minecraft.client.gui.components.AbstractWidget) w;
            }
        }
        final int bx = lowest != null ? lowest.getX() : screen.width / 2 - 100;
        final int bw = lowest != null ? lowest.getWidth() : 200;
        final int bh = lowest != null ? lowest.getHeight() : 20;
        final int by = lowest != null ? lowest.getY() + bh + 4 : screen.height / 2 + 60;
        Screens.getButtons(screen).add(Button.builder(Component.literal(label), b -> {
            attempt = 0;
            connect(screen);
        }).bounds(bx, by, bw, bh).build());

        if (instance.auto.get() && attempt < DELAYS.length) {
            nextAt = System.currentTimeMillis() + DELAYS[attempt] * 1000L;
            attempt++;
        } else {
            nextAt = 0;
        }

        ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> {
            if (!instance.auto.get()) {
                return;
            }
            String text;
            if (nextAt > 0) {
                long left = Math.max(0, (nextAt - System.currentTimeMillis() + 999) / 1000);
                text = Lang.t("Reconnecting in") + " " + left + " s (" + attempt + "/" + DELAYS.length + ")";
                if (System.currentTimeMillis() >= nextAt) {
                    nextAt = 0;
                    connect(s);
                }
            } else {
                text = Lang.t("Auto reconnect stopped");
            }
            graphics.drawString(mc.font, text, bx + bw / 2 - mc.font.width(text) / 2, by + bh + 6, 0xFFE0E0E0);
        });
        ScreenEvents.remove(screen).register(s -> {
            if (!connecting) {
                attempt = 0;
                nextAt = 0;
            }
        });
    }

    /** Rozlacza i od razu wchodzi ponownie na ten sam serwer (np. po wlaczeniu Replay). */
    public static void rejoin(ServerData server) {
        Minecraft mc = Minecraft.getInstance();
        last = server;
        mc.disconnect(new TitleScreen(), false);
        connect(null);
    }

    /** Laczy z ostatnim serwerem; ConnectScreen.startConnecting wolane refleksja, bo sygnatura rozni sie miedzy wersjami. */
    private static void connect(Screen from) {
        if (last == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        connecting = true;
        nextAt = 0;
        try {
            Screen parent = new JoinMultiplayerScreen(new TitleScreen());
            for (java.lang.reflect.Method m : net.minecraft.client.gui.screens.ConnectScreen.class.getDeclaredMethods()) {
                Class<?>[] types = m.getParameterTypes();
                // nazwy metod sa w grze zamienione, wiec szukamy po sygnaturze: statyczna, z Screen i ServerData
                if (!java.lang.reflect.Modifier.isStatic(m.getModifiers()) || types.length < 5
                        || !java.util.Arrays.asList(types).contains(ServerData.class)
                        || !java.util.Arrays.asList(types).contains(Screen.class)
                        || !java.util.Arrays.asList(types).contains(ServerAddress.class)) {
                    continue;
                }
                Object[] args = new Object[types.length];
                for (int i = 0; i < types.length; i++) {
                    if (types[i] == Screen.class) {
                        args[i] = parent;
                    } else if (types[i] == Minecraft.class) {
                        args[i] = mc;
                    } else if (types[i] == ServerAddress.class) {
                        args[i] = ServerAddress.parseString(last.ip);
                    } else if (types[i] == ServerData.class) {
                        args[i] = last;
                    } else if (types[i] == boolean.class) {
                        args[i] = false;
                    }
                }
                m.setAccessible(true);
                m.invoke(null, args);
                return;
            }
        } catch (Throwable t) {
            connecting = false;
        }
    }
}
