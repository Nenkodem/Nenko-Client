package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;

import java.util.ArrayList;
import java.util.List;

/**
 * Calkiem nowe menu glowne Nenko Client (osobny ekran, nie przerobka menu Minecrafta, wiec przyciski innych modow
 * w zwyklym menu nie przeszkadzaja). Przycisk na dole wraca do zwyklego menu Minecrafta.
 */
public class NenkoMainMenu extends NenkoMenuBase {
    public NenkoMainMenu() {
        super(Component.literal("Nenko Client"));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int baseY() {
        return Math.max(40, Math.min(this.height / 4 + 12, this.height - 190));
    }

    @Override
    protected int headingY() {
        return baseY() - 34;
    }

    @Override
    protected void switchToVanilla() {
        ClientSettings.nenkoMenu = false;
        NenkoConfig.save(NenkoClient.MODULES);
        Minecraft.getInstance().setScreen(new TitleScreen());
    }

    @Override
    protected List<Item> items() {
        Minecraft mc = Minecraft.getInstance();
        Screen self = this;
        int cx = this.width / 2;
        int y = baseY();
        List<Item> items = new ArrayList<>();
        items.add(button(cx - 100, y, 200, Component.translatable("menu.singleplayer").getString(), "singleplayer",
                () -> mc.setScreen(new SelectWorldScreen(self))));
        y += 24;
        items.add(button(cx - 100, y, 200, Component.translatable("menu.multiplayer").getString(), "multiplayer",
                () -> mc.setScreen(mc.options.skipMultiplayerWarning
                        ? new JoinMultiplayerScreen(self) : new SafetyScreen(self))));
        y += 24;
        if (modMenu(self) != null) {
            items.add(button(cx - 100, y, 200, Lang.t("Mods"), "mods", () -> mc.setScreen(modMenu(self))));
            y += 24;
        }
        items.add(new Item(cx - 100, y, 200, 20, "Nenko Client", null, false, true, true,
                () -> mc.setScreen(new ClickGuiScreen(self))));
        y += 26;
        List<String[]> defs = new ArrayList<>();
        defs.add(new String[] {"settings", Lang.t("Settings")});
        defs.add(new String[] {"gallery", Lang.t("Gallery")});
        defs.add(new String[] {"friends", Lang.tr("ui.friends", "Friends")});
        if (pl.nenko.client.module.impl.ReplayModule.active()) {
            defs.add(new String[] {"replay", Lang.t("Replays")});
        }
        items.addAll(tiles(cx, y, defs, id -> switch (id) {
            case "settings" -> () -> mc.setScreen(new ClientSettingsScreen(self));
            case "gallery" -> () -> mc.setScreen(new GalleryScreen(self));
            case "friends" -> () -> mc.setScreen(new FriendsScreen(self));
            default -> () -> mc.setScreen(new ReplaysScreen(self));
        }));
        y += 40;
        items.add(button(cx - 100, y, 98, Component.translatable("menu.options").getString(), "options",
                () -> mc.setScreen(new OptionsScreen(self, mc.options))));
        items.add(button(cx + 2, y, 98, Component.translatable("menu.quit").getString(), "quit", mc::stop));
        return items;
    }

    /** Ekran Mod Menu, jesli ten mod jest zainstalowany (bez twardej zaleznosci). */
    private static Screen modMenu(Screen parent) {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
            return (Screen) c.getConstructor(Screen.class).newInstance(parent);
        } catch (Throwable t) {
            return null;
        }
    }
}
