package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import pl.nenko.client.CapeManager;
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

    @Override
    protected int blockH() {
        return ((modMenu(this) != null ? 3 : 2) + (CapeManager.ownsSelf() ? 1 : 0)) * STEP + 14 + BTN_H;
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
        items.add(button(cx - BTN_W / 2, y, BTN_W, Component.translatable("menu.singleplayer").getString(), null,
                () -> mc.setScreen(new SelectWorldScreen(self))));
        y += STEP;
        items.add(button(cx - BTN_W / 2, y, BTN_W, Component.translatable("menu.multiplayer").getString(), null,
                () -> mc.setScreen(mc.options.skipMultiplayerWarning
                        ? new JoinMultiplayerScreen(self) : new SafetyScreen(self))));
        y += STEP;
        // sklep na razie widza tylko wlasciciele
        if (CapeManager.ownsSelf()) {
            items.add(button(cx - BTN_W / 2, y, BTN_W, Lang.t("Shop"), null,
                    () -> mc.setScreen(CosmeticsScreen.shop(self))));
            y += STEP;
        }
        if (modMenu(self) != null) {
            items.add(button(cx - BTN_W / 2, y, BTN_W, Lang.t("Mods"), null, () -> mc.setScreen(modMenu(self))));
            y += STEP;
        }
        y += 14;
        items.add(button(cx - BTN_W / 2, y, HALF_W, Component.translatable("menu.options").getString(), null,
                () -> mc.setScreen(new OptionsScreen(self, mc.options))));
        items.add(button(cx + 2, y, HALF_W, Component.translatable("menu.quit").getString(), null, mc::stop));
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
