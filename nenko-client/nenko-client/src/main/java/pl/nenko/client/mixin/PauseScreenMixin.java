package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ReplayModule;
import pl.nenko.client.replay.ReplayRecorder;

/** Przyciski nagrywania Replay w menu pauzy (lewy gorny rog): start, a po starcie pauza / zakoncz / usun. */
@Mixin(PauseScreen.class)
public abstract class PauseScreenMixin extends Screen {
    protected PauseScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void nenko$replayButtons(CallbackInfo ci) {
        if (!ReplayModule.active() || this.minecraft == null || this.minecraft.level == null) {
            return;
        }
        int x = 10;
        int y = 10;
        int w = 150;
        if (!ReplayRecorder.isAvailable()) {
            Button off = Button.builder(Component.literal("Replay: starts on next join"), b -> {
            }).bounds(x, y, w, 20).build();
            off.active = false;
            this.addRenderableWidget(off);
            return;
        }
        if (!ReplayRecorder.isMarked()) {
            this.addRenderableWidget(Button.builder(Component.literal("Start recording"), b -> {
                ReplayRecorder.startRecording();
                this.rebuildWidgets();
            }).bounds(x, y, w, 20).build());
            return;
        }
        String pause = ReplayRecorder.isPaused() ? "Resume recording" : "Pause recording";
        this.addRenderableWidget(Button.builder(Component.literal(pause), b -> {
            ReplayRecorder.togglePause();
            this.rebuildWidgets();
        }).bounds(x, y, w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Finish recording"), b -> {
            ReplayRecorder.finishRecording();
            this.rebuildWidgets();
        }).bounds(x, y + 24, w, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Delete recording"), b -> {
            ReplayRecorder.deleteRecording();
            this.rebuildWidgets();
        }).bounds(x, y + 48, w, 20).build());
    }
}
