package pl.nenko.client.mixin;

import pl.nenko.client.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.gui.ReplaysScreen;
import pl.nenko.client.module.impl.ReplayModule;
import pl.nenko.client.gui.ReplayPauseUi;
import pl.nenko.client.ReplayPlayer;
import pl.nenko.client.ReplayRecorder;

/**
 * Menu pauzy: kwadratowe przyciski Replay z prawej strony pierwszego przycisku.
 * Przed startem: nagrywaj + lista nagran; w trakcie: pauza / zakoncz / usun + lista.
 */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void nenko$replayButtons(CallbackInfo ci) {
        ReplayPauseUi.clear();
        if (this.minecraft == null || this.minecraft.level == null) {
            return;
        }
        if (ReplayPlayer.isPlaying()) {
            // sterowanie odtwarzaniem jest na ekranie (pasek na dole), nie w menu pauzy
            return;
        }
        if (!ReplayModule.active()) {
            return;
        }
        Button anchor = null;
        for (var child : this.children()) {
            if (child instanceof Button b && (anchor == null || b.getY() < anchor.getY())) {
                anchor = b;
            }
        }
        int x = anchor != null ? anchor.getX() + anchor.getWidth() + 4 : this.width / 2 + 106;
        int y = anchor != null ? anchor.getY() : this.height / 4 + 24;
        if (!ReplayRecorder.isAvailable()) {
            this.addRenderableWidget(ReplayPauseUi.make(x, y, "resume", "Replay starts on your next server join", () -> {
            }, false));
            x += 22;
        } else if (!ReplayRecorder.isMarked()) {
            this.addRenderableWidget(ReplayPauseUi.make(x, y, "resume", "Start recording", () -> {
                ReplayRecorder.startRecording();
                this.rebuildWidgets();
            }, true));
            x += 22;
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
            this.addRenderableWidget(ReplayPauseUi.make(x + 44, y, "trash", "Delete recording", () -> {
                net.minecraft.client.Minecraft.getInstance().setScreen(new pl.nenko.client.gui.ConfirmScreen(
                        (net.minecraft.client.gui.screens.Screen) (Object) this, "Delete recording?",
                        "The current recording will be permanently deleted.", "Delete", ReplayRecorder::deleteRecording));
            }, true));
            x += 66;
        }
    }
}
