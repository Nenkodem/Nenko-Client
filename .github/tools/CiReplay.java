package pl.nenko.client;

import net.minecraft.client.Minecraft;
import java.nio.file.Files;
import java.nio.file.Path;

/** Tylko w CI: nagrywa, zapisuje i odtwarza replay. */
public final class CiReplay {
    private static int inWorld, outWorld;
    private static boolean saved, started;

    public static void tick(Minecraft mc) {
        try {
            if (mc.level != null && !started) {
                inWorld++;
                if (inWorld == 60) { ReplayRecorder.startRecording(); System.out.println("CIREPLAY start, marked=" + ReplayRecorder.isMarked()); }
                if (inWorld == 260) { ReplayRecorder.finishRecording(); System.out.println("CIREPLAY finish"); }
                if (inWorld == 280) {
                    var f = ReplayRecorder.class.getDeclaredField("pending");
                    f.setAccessible(true);
                    var p = (ReplayRecorder.Pending) f.get(null);
                    if (p != null) ReplayRecorder.resolvePending(p, true, "citest");
                    saved = true;
                    System.out.println("CIREPLAY saved");
                }
            }
            if (mc.level == null && saved && !started && ++outWorld == 100) {
                try (var s = Files.walk(mc.gameDirectory.toPath())) {
                    Path clip = s.filter(x -> x.toString().endsWith(".nrpl")).findFirst().orElse(null);
                    System.out.println("CIREPLAY clip=" + clip);
                    started = true;
                    if (clip != null) ReplayPlayer.start(clip);
                }
            } else if (started && ++outWorld % 40 == 0 && outWorld < 500) {
                System.out.println("CIREPLAY playing=" + ReplayPlayer.isPlaying() + " level=" + (mc.level != null)
                        + " screen=" + (mc.screen == null ? null : mc.screen.getClass().getSimpleName()));
            }
        } catch (Throwable t) {
            System.out.println("CIREPLAY error");
            t.printStackTrace();
        }
    }
}
