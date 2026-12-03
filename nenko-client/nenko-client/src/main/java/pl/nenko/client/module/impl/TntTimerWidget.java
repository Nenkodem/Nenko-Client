package pl.nenko.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;

import java.util.List;
import java.util.Locale;

/**
 * Pokazuje, ile zostalo do wybuchu najblizszego odpalonego TNT w poblizu gracza.
 * Kolor zmienia sie plynnie z zielonego na czerwony, im blizej wybuchu.
 */
public class TntTimerWidget extends TextWidget {
    private static final double RANGE = 16.0;
    /** Domyslny lont TNT w tickach (4 sekundy). */
    private static final float FULL_FUSE = 80f;

    private static final int GREEN = 0xFF2ECC71;
    private static final int RED = 0xFFE74C3C;

    private static TntTimerWidget instance;

    public TntTimerWidget(int x, int y) {
        super("tnt", "TNT", true, x, y, TntTimerWidget::label);
        instance = this;
    }

    private static List<PrimedTnt> nearby() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return List.of();
        }
        return mc.level.getEntitiesOfClass(PrimedTnt.class, mc.player.getBoundingBox().inflate(RANGE));
    }

    /** Najkrotszy pozostaly lont w tickach albo -1, gdy nic nie jest odpalone. */
    private static int shortestFuse(List<PrimedTnt> list) {
        if (list.isEmpty()) {
            return -1;
        }
        int fuse = Integer.MAX_VALUE;
        for (PrimedTnt tnt : list) {
            fuse = Math.min(fuse, tnt.getFuse());
        }
        return Math.max(0, fuse);
    }

    private static String label() {
        List<PrimedTnt> list = nearby();
        int fuse = shortestFuse(list);
        if (fuse < 0) {
            return "TNT --";
        }
        String time = String.format(Locale.ROOT, "%.1fs", fuse / 20.0);
        return list.size() > 1 ? "TNT " + time + " x" + list.size() : "TNT " + time;
    }

    private static int lerp(int from, int to, float t) {
        int r = (int) (((from >> 16) & 0xFF) * (1 - t) + ((to >> 16) & 0xFF) * t);
        int g = (int) (((from >> 8) & 0xFF) * (1 - t) + ((to >> 8) & 0xFF) * t);
        int b = (int) ((from & 0xFF) * (1 - t) + (to & 0xFF) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** Zielony przy pelnym lontcie, czerwony tuz przed wybuchem. */
    @Override
    protected int getColor() {
        int fuse = shortestFuse(nearby());
        if (fuse < 0) {
            return GREEN;
        }
        float t = 1f - Math.min(1f, fuse / FULL_FUSE);
        return lerp(GREEN, RED, t);
    }

    @Override
    protected int getTextColor() {
        return getColor();
    }

    /** Na HUD nie rysujemy okienka - licznik jest nametagiem przy samym TNT (EntityRendererMixin). */
    @Override
    public boolean shouldRender() {
        return false;
    }

    /**
     * Napis dla TNT jako prawdziwy nametag w swiecie (uzywany przez EntityRendererMixin):
     * jest przyczepiony do TNT i vanilla sama go skaluje z odlegloscia. null = nie pokazuj.
     */
    public static Component tagFor(Entity entity, double distanceSq) {
        TntTimerWidget self = instance;
        if (self == null || !self.isEnabled() || !(entity instanceof PrimedTnt tnt) || distanceSq > RANGE * RANGE) {
            return null;
        }
        int fuse = Math.max(0, tnt.getFuse());
        int color = lerp(GREEN, RED, 1f - Math.min(1f, fuse / FULL_FUSE));
        return Component.literal(String.format(Locale.ROOT, "%.1fs", fuse / 20.0))
                .withStyle(style -> style.withColor(color & 0xFFFFFF));
    }
}
