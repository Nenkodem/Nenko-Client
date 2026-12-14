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

    private int baseY() {
        return Math.max(44, (this.height - 190) / 2 + 20);
    }

    @Override
    protected int headingY() {
        return baseY() - 34;
    }

    @Override
    protected void switchToVanilla() {
        ClientSettings.nenkoPause = false;
        NenkoConfig.save(NenkoClient.MODULES);
        Minecraft.getInstance().setScreen(new PauseScreen(true));
    }

    @Override
    protected void init() {
        ReplayPauseUi.clear();
        vanilla = new PauseScreen(true);
        vanilla.init(Minecraft.getInstance(), this.width, this.height);
        addReplayControls();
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
        items.add(button(cx - 100, y, 200, label("menu.returnToGame"), null,
                back != null ? back : () -> mc.setScreen(null)));
        y += 24;
        Runnable adv = vanillaAction("gui.advancements");
        Runnable stats = vanillaAction("gui.stats");
        if (adv != null && stats != null) {
            items.add(button(cx - 100, y, 98, label("gui.advancements"), null, adv));
            items.add(button(cx + 2, y, 98, label("gui.stats"), null, stats));
            y += 24;
        }
        items.add(new Item(cx - 100, y, 200, 20, "Nenko Client", null, false, true, true,
                () -> mc.setScreen(new ClickGuiScreen(self))));
        y += 26;
        List<String[]> defs = new ArrayList<>();
        defs.add(new String[] {"settings", Lang.t("Settings")});
        defs.add(new String[] {"gallery", Lang.t("Gallery")});
        defs.add(new String[] {"friends", Lang.tr("ui.friends", "Friends")});
        if (ReplayModule.active()) {
            defs.add(new String[] {"replay", Lang.t("Replays")});
        }
        items.addAll(tiles(cx, y, defs, id -> switch (id) {
            case "settings" -> () -> mc.setScreen(new ClientSettingsScreen(self));
            case "gallery" -> () -> mc.setScreen(new GalleryScreen(self));
            case "friends" -> () -> mc.setScreen(new FriendsScreen(self));
            default -> () -> mc.setScreen(new ReplaysScreen(self));
        }));
        y += 40;
        Runnable options = vanillaAction("menu.options");
        Runnable lan = vanillaAction("menu.shareToLan");
        if (options != null) {
            items.add(button(cx - 100, y, lan != null ? 98 : 200, label("menu.options"), "options", options));
            if (lan != null) {
                items.add(button(cx + 2, y, 98, label("menu.shareToLan"), null, lan));
            }
            y += 24;
        }
        Runnable quit = vanillaAction("menu.returnToMenu", "menu.disconnect");
        if (quit != null) {
            items.add(button(cx - 100, y, 200, label(mc.hasSingleplayerServer() ? "menu.returnToMenu"
                    : "menu.disconnect"), "quit", quit));
        }
        return items;
    }

    private void addReplayControls() {
        if (this.minecraft == null || this.minecraft.level == null || ReplayPlayer.isPlaying() || !ReplayModule.active()) {
            return;
        }
        int x = this.width / 2 + 104;
        int y = baseY();
        if (!ReplayRecorder.isAvailable()) {
            this.addRenderableWidget(ReplayPauseUi.make(x, y, "resume", "Replay starts on your next server join", () -> {
            }, false));
        } else if (!ReplayRecorder.isMarked()) {
            this.addRenderableWidget(ReplayPauseUi.make(x, y, "resume", "Start recording", () -> {
                ReplayRecorder.startRecording();
                this.rebuildWidgets();
            }, true));
        } else {
            boolean paused = ReplayRecorder.isPaused();
            this.addRenderableWidget(ReplayPauseUi.make(x, y, paused ? "resume" : "pause",
                    paused ? Lang.t("Resume recording") : Lang.t("Pause recording"), () -> {
                        ReplayRecorder.togglePause();
                        this.rebuildWidgets();
                    }, true));
            this.addRenderableWidget(ReplayPauseUi.make(x + 22, y, "stop", "Finish recording", () -> {
                ReplayRecorder.finishRecording();
                this.rebuildWidgets();
            }, true));
            this.addRenderableWidget(ReplayPauseUi.make(x + 44, y, "trash", "Delete recording", () ->
                    Minecraft.getInstance().setScreen(new ConfirmScreen(this, "Delete recording?",
                            "The current recording will be permanently deleted.", "Delete",
                            ReplayRecorder::deleteRecording)), true));
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        ReplayPauseUi.draw(g);
    }
}
