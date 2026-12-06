package pl.nenko.client.module.impl;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import pl.nenko.client.module.Module;

import java.util.Locale;

/**
 * TNT timer: nad podpalonym TNT pojawia sie prawdziwy nametag z czasem do wybuchu
 * (rysowany przez EntityRendererMixin). Kolor zmienia sie z zielonego na czerwony.
 * To zwykla funkcja, nie element HUD - nie ma wlasnego okienka ani pozycji na ekranie.
 */
public class TntTimerModule extends Module {
    private static final double RANGE = 16.0;
    /** Domyslny lont TNT w tickach (4 sekundy). */
    private static final float FULL_FUSE = 80f;

    private static final int GREEN = 0xFF2ECC71;
    private static final int RED = 0xFFE74C3C;

    private static TntTimerModule instance;

    public TntTimerModule() {
        super("tnt", "TNT timer", true);
        instance = this;
    }

    private static int lerp(int from, int to, float t) {
        int r = (int) (((from >> 16) & 0xFF) * (1 - t) + ((to >> 16) & 0xFF) * t);
        int g = (int) (((from >> 8) & 0xFF) * (1 - t) + ((to >> 8) & 0xFF) * t);
        int b = (int) ((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Napis dla TNT jako nametag w swiecie (uzywany przez EntityRendererMixin); null = nie pokazuj. */
    public static Component tagFor(Entity entity, double distanceSq) {
        TntTimerModule self = instance;
        if (self == null || !self.isEnabled() || !(entity instanceof PrimedTnt tnt) || distanceSq > RANGE * RANGE) {
            return null;
        }
        int fuse = Math.max(0, tnt.getFuse());
        int color = lerp(GREEN, RED, 1f - Math.min(1f, fuse / FULL_FUSE));
        return Component.literal(String.format(Locale.ROOT, "%.1fs", fuse / 20.0))
                .withStyle(style -> style.withColor(color & 0xFFFFFF));
    }
}
