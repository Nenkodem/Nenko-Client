package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;
import pl.nenko.client.ReplayPlayer;
import pl.nenko.client.ReplayRecorder;
import pl.nenko.client.mixin.ButtonAccessor;
import pl.nenko.client.module.impl.ReplayModule;

import java.util.ArrayList;
import java.util.List;

/**
 * Wlasne menu pauzy Nenko Client (osobny ekran). Akcje Minecrafta (powrot do gry, osiagniecia, statystyki, opcje,
 * LAN, zapis i wyjscie) wywolujemy z prawdziwego, ukrytego ekranu pauzy, wiec dzialaja tak samo jak w oryginale.
 */
public class NenkoPauseMenu extends NenkoMenuBase {
    private PauseScreen vanilla;

    public NenkoPauseMenu() {
        super(Component.translatable("menu.game"));
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    protected int blockH() {
        return 4 * STEP + 14 + BTN_H;
    }

    @Override
    protected void switchToVanilla() {
        ClientSettings.nenkoPause = false;
        NenkoConfig.save(NenkoClient.MODULES);
        Minecraft.getInstance().setScreen(new PauseScreen(true));
    }

    @Override
    protected void init() {
        vanilla = new PauseScreen(true);
        vanilla.init(this.width, this.height);
        ReplayPauseUi.clear();
    }

    private Runnable vanillaAction(String... keys) {
        if (vanilla == null) {
            return null;
        }
        for (var child : vanilla.children()) {
            if (child instanceof Button b && b.getMessage().getContents() instanceof TranslatableContents tc) {
                for (String key : keys) {
                    if (tc.getKey().equals(key)) {
                        return () -> ((ButtonAccessor) b).nenko$onPress().onPress(b);
                    }
                }
            }
        }
        return null;
    }

    private static String label(String key) {
        return Component.translatable(key).getString();
    }

    @Override
    protected List<Item> items() {
        Minecraft mc = Minecraft.getInstance();
        Screen self = this;
        int cx = this.width / 2;
        int y = baseY();
        List<Item> items = new ArrayList<>();
        Runnable back = vanillaAction("menu.returnToGame");
        items.add(button(cx - BTN_W / 2, y, BTN_W, label("menu.returnToGame"), null,
                back != null ? back : () -> mc.setScreen(null)));
        addReplayControls(items, y);
        y += STEP;
        Runnable adv = vanillaAction("gui.advancements");
        Runnable stats = vanillaAction("gui.stats");
        if (adv != null && stats != null) {
            items.add(button(cx - BTN_W / 2, y, HALF_W, label("gui.advancements"), null, adv));
            items.add(button(cx + 2, y, HALF_W, label("gui.stats"), null, stats));
            y += STEP;
        }
        y += 14;
        items.add(button(cx - BTN_W / 2, y, BTN_W, Lang.t("Wardrobe"), null,
                () -> mc.setScreen(new WardrobeScreen(self))));
        y += STEP;
        Runnable options = vanillaAction("menu.options");
        Runnable lan = vanillaAction("menu.shareToLan");
        if (options != null) {
            items.add(button(cx - BTN_W / 2, y, lan != null ? HALF_W : BTN_W, label("menu.options"), null, options));
            if (lan != null) {
                items.add(button(cx + 2, y, HALF_W, label("menu.shareToLan"), null, lan));
            }
            y += STEP;
        }
        Runnable quit = vanillaAction("menu.returnToMenu", "menu.disconnect");
        if (quit != null) {
            items.add(button(cx - BTN_W / 2, y, BTN_W, label(mc.hasSingleplayerServer() ? "menu.returnToMenu"
                    : "menu.disconnect"), null, quit));
        }
        return items;
    }

    /** Sterowanie nagrywaniem: male przyciski Nenko po prawej stronie "Back to Game". */
    private void addReplayControls(List<Item> items, int y) {
        if (this.minecraft == null || this.minecraft.level == null || ReplayPlayer.isPlaying() || !ReplayModule.active()) {
            return;
        }
        int x = this.width / 2 + BTN_W / 2 + 6;
        if (!ReplayRecorder.isAvailable()) {
            items.add(iconButton(x, y, "play", Lang.t("Replay starts on your next server join"), () -> {
            }, false));
        } else if (!ReplayRecorder.isMarked()) {
            items.add(iconButton(x, y, "play", Lang.t("Start recording"), ReplayRecorder::startRecording, true));
        } else {
            boolean paused = ReplayRecorder.isPaused();
            Screen self = this;
            items.add(iconButton(x, y, paused ? "play" : "pause",
                    paused ? Lang.t("Resume recording") : Lang.t("Pause recording"), ReplayRecorder::togglePause, true));
            items.add(iconButton(x + BTN_H + 4, y, "save", Lang.t("Finish recording"), ReplayRecorder::finishRecording, true));
            items.add(iconButton(x + 2 * (BTN_H + 4), y, "trash", Lang.t("Delete recording"), () ->
                    Minecraft.getInstance().setScreen(new ConfirmScreen(self, "Delete recording?",
                            "The current recording will be permanently deleted.", "Delete",
                            ReplayRecorder::deleteRecording)), true));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
    }
}
