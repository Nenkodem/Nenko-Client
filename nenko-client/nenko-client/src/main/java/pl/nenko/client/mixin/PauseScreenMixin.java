package pl.nenko.client.mixin;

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
import pl.nenko.client.replay.ReplayPauseUi;
import pl.nenko.client.replay.ReplayRecorder;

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
        if (!ReplayModule.active() || this.minecraft == null || this.minecraft.level == null) {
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
        Minecraft mc = this.minecraft;

        if (!ReplayRecorder.isAvailable()) {
            this.addRenderableWidget(ReplayPauseUi.make(x, y, "rec", "Replay starts on your next server join", () -> {
            }, false));
            x += 22;
        } else if (!ReplayRecorder.isMarked()) {
            this.addRenderableWidget(ReplayPauseUi.make(x, y, "rec", "Start recording", () -> {
                ReplayRecorder.startRecording();
                this.rebuildWidgets();
            }, true));
            x += 22;
        } else {
            boolean paused = ReplayRecorder.isPaused();
            this.addRenderableWidget(ReplayPauseUi.make(x, y, paused ? "resume" : "pause",
                    paused ? "Resume recording" : "Pause recording", () -> {
                        ReplayRecorder.togglePause();
                        this.rebuildWidgets();
                    }, true));
            this.addRenderableWidget(ReplayPauseUi.make(x + 22, y, "stop", "Finish recording", () -> {
                ReplayRecorder.finishRecording();
                this.rebuildWidgets();
            }, true));
            this.addRenderableWidget(ReplayPauseUi.make(x + 44, y, "trash", "Delete recording", () -> {
                ReplayRecorder.deleteRecording();
                this.rebuildWidgets();
            }, true));
            x += 66;
        }
        this.addRenderableWidget(ReplayPauseUi.make(x, y, "list", "Saved replays",
                () -> mc.setScreen(new ReplaysScreen(this)), true));
    }
}
