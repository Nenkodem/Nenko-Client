package pl.nenko.client.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Compat;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Wlasne menu glowne Nenko Client: zastepuje przyciski menu Minecrafta (nie zmienia tla, logo ani reszty ekranu)
 * i dodaje przyciski Nenko. Maly przycisk w lewym gornym rogu przelacza od razu na zwykle menu Minecrafta.
 */
public final class TitleMenu {
    private static final Set<String> VANILLA_KEYS = Set.of("menu.singleplayer", "menu.multiplayer", "menu.online",
            "menu.options", "menu.quit");

    /** Przycisk Replay dodawany przez TitleScreenMixin (chowany razem z przyciskami Minecrafta). */
    public static AbstractWidget replayButton;

    private static final List<AbstractWidget> HIDDEN = new ArrayList<>();
    private static boolean mousePrev;

    private TitleMenu() {
    }

    public static void attach(Screen screen) {
        HIDDEN.clear();
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget w && isVanillaMain(w)) {
                HIDDEN.add(w);
            }
        }
        if (replayButton != null) {
            HIDDEN.add(replayButton);
        }
        applyVisibility();
        ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> render(s, g, mx, my));
        ScreenEvents.remove(screen).register(s -> HIDDEN.clear());
    }

    private static boolean isVanillaMain(AbstractWidget w) {
        return w.getMessage().getContents() instanceof TranslatableContents tc && VANILLA_KEYS.contains(tc.getKey());
    }

    private static void applyVisibility() {
        boolean show = !ClientSettings.nenkoMenu;
        for (AbstractWidget w : HIDDEN) {
            w.visible = show;
            w.active = show;
        }
    }

    private record Item(int x, int y, int w, int h, String label, String icon, Runnable action) {
        boolean hit(int mx, int my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static void render(Screen screen, GuiGraphics g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        boolean down = GLFW.glfwGetMouseButton(Compat.windowHandle(mc.getWindow()), GLFW.GLFW_MOUSE_BUTTON_LEFT)
                == GLFW.GLFW_PRESS;
        boolean click = down && !mousePrev;
        mousePrev = down;

        // przelacznik menu (zawsze widoczny)
        String label = ClientSettings.nenkoMenu ? Lang.t("Minecraft menu") : Lang.t("Nenko menu");
        int tw = mc.font.width(label) + 14;
        boolean toggleHover = mx >= 6 && mx < 6 + tw && my >= 6 && my < 22;
        Ui.button(g, 6, 6, tw, 16, label, toggleHover);
        if (click && toggleHover) {
            ClientSettings.nenkoMenu = !ClientSettings.nenkoMenu;
            NenkoConfig.save(NenkoClient.MODULES);
            applyVisibility();
            return;
        }
        if (!ClientSettings.nenkoMenu) {
            return;
        }

        int cx = screen.width / 2;
        int y0 = Math.min(screen.height / 4 + 48, screen.height - 140);
        List<Item> items = new ArrayList<>();
        items.add(new Item(cx - 100, y0, 200, 20, Component.translatable("menu.singleplayer").getString(), null,
                () -> mc.setScreen(new SelectWorldScreen(screen))));
        items.add(new Item(cx - 100, y0 + 24, 200, 20, Component.translatable("menu.multiplayer").getString(), null,
                () -> mc.setScreen(mc.options.skipMultiplayerWarning
                        ? new JoinMultiplayerScreen(screen) : new SafetyScreen(screen))));
        items.add(new Item(cx - 100, y0 + 48, 98, 20, Component.translatable("menu.options").getString(), null,
                () -> mc.setScreen(new OptionsScreen(screen, mc.options))));
        items.add(new Item(cx + 2, y0 + 48, 98, 20, Component.translatable("menu.quit").getString(), null,
                mc::stop));
        items.add(new Item(cx - 100, y0 + 78, 200, 20, "Nenko Client", null,
                () -> mc.setScreen(new ClickGuiScreen())));

        // rzad z ikonami: ustawienia, galeria, znajomi, replaye
        List<Item> tiles = new ArrayList<>();
        int ty = y0 + 102;
        List<String[]> defs = new ArrayList<>();
        defs.add(new String[] {"settings", Lang.t("Settings"), "settings"});
        defs.add(new String[] {"gallery", Lang.t("Gallery"), "gallery"});
        defs.add(new String[] {"friends", Lang.tr("ui.friends", "Friends"), "friends"});
        if (pl.nenko.client.module.impl.ReplayModule.active()) {
            defs.add(new String[] {"replay", Lang.t("Replays"), "replay"});
        }
        int n = defs.size();
        int gap = 4;
        int tileW = (200 - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            String id = defs.get(i)[0];
            Runnable action = switch (id) {
                case "settings" -> () -> mc.setScreen(new ClientSettingsScreen());
                case "gallery" -> () -> mc.setScreen(new GalleryScreen(screen));
                case "friends" -> () -> mc.setScreen(new FriendsScreen());
                default -> () -> mc.setScreen(new ReplaysScreen(screen));
            };
            tiles.add(new Item(cx - 100 + i * (tileW + gap), ty, tileW, 30, defs.get(i)[1], defs.get(i)[2], action));
        }

        for (Item it : items) {
            boolean hover = it.hit(mx, my);
            Ui.button(g, it.x(), it.y(), it.w(), it.h(), it.label(), hover);
            if (click && hover) {
                it.action().run();
                return;
            }
        }
        for (Item it : tiles) {
            boolean hover = it.hit(mx, my);
            Ui.button(g, it.x(), it.y(), it.w(), it.h(), "", hover);
            Icons.draw(g, it.icon(), it.x() + (it.w() - 14) / 2, it.y() + 3, 14, Theme.TEXT);
            float scale = Math.min(0.8f, (it.w() - 4) / (float) mc.font.width(it.label()));
            Ui.centeredText(g, it.label(), it.x() + it.w() / 2, it.y() + 19, scale, Theme.TEXT);
            if (click && hover) {
                it.action().run();
                return;
            }
        }
    }
}
