package pl.nenko.client;

import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.nio.file.Path;

/** Tylko w CI: nagrywa, zapisuje i odtwarza replay. */
public final class CiReplay {
    private static int inWorld, outWorld, calls, pre, frames;
    private static boolean saved, started, hooked, hud, world;

    public static void tick(Minecraft mc) {
        try {
            if (!hooked) {
                hooked = true;
                net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(c -> {
                    if (++pre % 20 == 0) NenkoClient.LOGGER.info("{}", "CIREPLAY pre=" + pre + " post=" + calls + " level=" + (c.level != null));
                });
                Compat.registerHud(g -> {
                    if (++frames % 50 == 0 && mc.player != null && frames < 1200) NenkoClient.LOGGER.info("{}", "CIREPLAY stan frames=" + frames + " playerTicks=" + mc.player.tickCount + " gameTime=" + mc.level.getGameTime() + " paused=" + mc.isPaused()
                            + " screen=" + mc.screen + " delta=" + mc.getDeltaTracker().getGameTimeDeltaTicks() + " frozen=" + mc.level.tickRateManager().isFrozen());
                    if (frames % 20 == 0 && frames < 600) NenkoClient.LOGGER.info("{}", "CIREPLAY frames=" + frames + " pre=" + pre + " post=" + calls + " level=" + (mc.level != null));
                    if (mc.level != null && mc.player == null && frames % 50 == 0) NenkoClient.LOGGER.info("{}", "CIREPLAY stan bez gracza, screen=" + mc.screen);
                    if (!hud && mc.level != null) { hud = true; NenkoClient.LOGGER.info("{}", "CIREPLAY hud rysuje"); }
                });
                Compat.registerWorldRender((pose, consumers, cam) -> {
                    if (!world) { world = true; NenkoClient.LOGGER.info("{}", "CIREPLAY swiat rysuje"); }
                });
            }
            if (++calls % 20 == 0 || calls < 10) {
                NenkoClient.LOGGER.info("{}", "CIREPLAY calls=" + calls + " inWorld=" + inWorld + " level=" + (mc.level != null)
                        + " screen=" + (mc.screen == null ? null : mc.screen.getClass().getSimpleName()));
            }
            if (mc.level != null && !started) {
                inWorld++;
                if (inWorld % 20 == 0) NenkoClient.LOGGER.info("{}", "CIREPLAY tick " + inWorld);
                if (inWorld == 60) { ReplayRecorder.startRecording(); NenkoClient.LOGGER.info("{}", "CIREPLAY start, marked=" + ReplayRecorder.isMarked()); }
                if (inWorld == 260) { ReplayRecorder.finishRecording(); NenkoClient.LOGGER.info("{}", "CIREPLAY finish"); }
                if (inWorld == 280) {
                    var f = ReplayRecorder.class.getDeclaredField("pending");
                    f.setAccessible(true);
                    var p = (ReplayRecorder.Pending) f.get(null);
                    if (p != null) ReplayRecorder.resolvePending(p, true, "citest");
                    saved = true;
                    NenkoClient.LOGGER.info("{}", "CIREPLAY saved");
                }
            }
            if (mc.level == null && saved && !started && ++outWorld == 100) {
                try (var s = Files.walk(mc.gameDirectory.toPath())) {
                    Path clip = s.filter(x -> x.toString().endsWith(".nrpl")).findFirst().orElse(null);
                    NenkoClient.LOGGER.info("{}", "CIREPLAY clip=" + clip);
                    started = true;
                    if (clip != null) ReplayPlayer.start(clip);
                }
            } else if (started && ++outWorld % 40 == 0 && outWorld < 500) {
                NenkoClient.LOGGER.info("{}", "CIREPLAY playing=" + ReplayPlayer.isPlaying() + " level=" + (mc.level != null)
                        + " screen=" + (mc.screen == null ? null : mc.screen.getClass().getSimpleName()));
            }
        } catch (Throwable t) {
            NenkoClient.LOGGER.info("{}", "CIREPLAY error");
            NenkoClient.LOGGER.error("CIREPLAY", t);
        }
    }
}
