package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.Theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Calkiem nowe menu glowne Nenko Client (osobny ekran, nie przerobka menu Minecrafta, wiec przyciski innych modow
 * w zwyklym menu nie przeszkadzaja). Przycisk w lewym gornym rogu wraca do zwyklego menu Minecrafta.
 */
public class NenkoMainMenu extends Screen {
    private record Item(int x, int y, int w, int h, String label, String icon, Runnable action) {
        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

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
        return Math.min(this.height / 4 + 40, this.height - 150);
    }

    private List<Item> items() {
        Minecraft mc = Minecraft.getInstance();
        Screen self = this;
        int cx = this.width / 2;
        int y0 = baseY();
        List<Item> items = new ArrayList<>();
        items.add(new Item(cx - 100, y0, 200, 20, Component.translatable("menu.singleplayer").getString(), null,
                () -> mc.setScreen(new SelectWorldScreen(self))));
        items.add(new Item(cx - 100, y0 + 24, 200, 20, Component.translatable("menu.multiplayer").getString(), null,
                () -> mc.setScreen(mc.options.skipMultiplayerWarning
                        ? new JoinMultiplayerScreen(self) : new SafetyScreen(self))));
        Screen mods = modMenu(self);
        int y = y0 + 48;
        if (mods != null) {
            items.add(new Item(cx - 100, y, 200, 20, Lang.t("Mods"), null, () -> mc.setScreen(modMenu(self))));
            y += 24;
        }
        items.add(new Item(cx - 100, y, 98, 20, Component.translatable("menu.options").getString(), null,
                () -> mc.setScreen(new OptionsScreen(self, mc.options))));
        items.add(new Item(cx + 2, y, 98, 20, Component.translatable("menu.quit").getString(), null, mc::stop));
        y += 30;
        items.add(new Item(cx - 100, y, 200, 20, "Nenko Client", null, () -> mc.setScreen(new ClickGuiScreen())));
        y += 24;

        List<String[]> defs = new ArrayList<>();
        defs.add(new String[] {"settings", Lang.t("Settings")});
        defs.add(new String[] {"gallery", Lang.t("Gallery")});
        defs.add(new String[] {"friends", Lang.tr("ui.friends", "Friends")});
        if (pl.nenko.client.module.impl.ReplayModule.active()) {
            defs.add(new String[] {"replay", Lang.t("Replays")});
        }
        int n = defs.size();
        int gap = 4;
        int tileW = (200 - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            String id = defs.get(i)[0];
            Runnable action = switch (id) {
                case "settings" -> () -> mc.setScreen(new ClientSettingsScreen());
                case "gallery" -> () -> mc.setScreen(new GalleryScreen(self));
                case "friends" -> () -> mc.setScreen(new FriendsScreen());
                default -> () -> mc.setScreen(new ReplaysScreen(self));
            };
            items.add(new Item(cx - 100 + i * (tileW + gap), y, tileW, 30, defs.get(i)[1], id, action));
        }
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

    private int toggleW() {
        return this.font.width(Lang.t("Minecraft menu")) + 14;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        Ui.text(g, "Nenko Client", this.width / 2 - Math.round(this.font.width("Nenko Client") * 3.0f / 2),
                baseY() - 42, 3.0f, Theme.ACCENT);
        for (Item it : items()) {
            boolean hover = it.hit(mouseX, mouseY);
            if (it.icon() == null) {
                Ui.button(g, it.x(), it.y(), it.w(), it.h(), it.label(), hover);
            } else if (it.h() == 30) {
                Ui.button(g, it.x(), it.y(), it.w(), it.h(), "", hover);
                Icons.draw(g, it.icon(), it.x() + (it.w() - 14) / 2, it.y() + 3, 14, Theme.TEXT);
                float scale = Math.min(0.8f, (it.w() - 4) / (float) this.font.width(it.label()));
                Ui.centeredText(g, it.label(), it.x() + it.w() / 2, it.y() + 19, scale, Theme.TEXT);
            }
        }
        String label = Lang.t("Minecraft menu");
        Ui.button(g, 6, 6, toggleW(), 16, label, mouseX >= 6 && mouseX < 6 + toggleW() && mouseY >= 6 && mouseY < 22);
        g.drawString(this.font, "Minecraft " + Minecraft.getInstance().getLaunchedVersion(), 6,
                this.height - 12, Theme.MUTED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            if (mx >= 6 && mx < 6 + toggleW() && my >= 6 && my < 22) {
                ClientSettings.nenkoMenu = false;
                NenkoConfig.save(NenkoClient.MODULES);
                Minecraft.getInstance().setScreen(new TitleScreen());
                return true;
            }
            for (Item it : items()) {
                if (it.hit(mx, my)) {
                    it.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
