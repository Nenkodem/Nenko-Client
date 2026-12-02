
package pl.nenko.client.module.impl;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.entity.item.PrimedTnt;
import pl.nenko.client.Theme;

import java.util.List;
import java.util.Locale;

/**
 * Pokazuje czas do wybuchu najblizszego odpalonego TNT.
 * Kolor zmienia sie plynnie z zielonego na czerwony.
 */
public class TntTimerWidget extends TextWidget {

    private static final double RANGE = 64.0;
    private static final float FULL_FUSE = 80f;

    private static final int GREEN = 0xFF2ECC71;
    private static final int RED = 0xFFE74C3C;

    public TntTimerWidget(int x, int y) {
        super("tnt", "TNT", true, x, y, TntTimerWidget::label);
    }

    private static List<PrimedTnt> nearby() {
        Minecraft mc = Minecraft.getInstance();

        if (mc.level == null || mc.player == null) {
            return List.of();
        }

        return mc.level.getEntitiesOfClass(
                PrimedTnt.class,
                mc.player.getBoundingBox().inflate(RANGE)
        );
    }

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

        return list.size() > 1
                ? "TNT " + time + " x" + list.size()
                : "TNT " + time;
    }

    private static int lerp(int from, int to, float t) {
        int r = (int) ((((from >> 16) & 0xFF) * (1 - t))
                + (((to >> 16) & 0xFF) * t));

        int g = (int) ((((from >> 8) & 0xFF) * (1 - t))
                + (((to >> 8) & 0xFF) * t));

        int b = (int) (((from & 0xFF) * (1 - t))
                + ((to & 0xFF) * t));

        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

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

    @Override
    public boolean shouldRender() {
        return false;
    }

    /**
     * Rysuje licznik nad kazdym odpalonym TNT.
     */
    public void renderWorld(GuiGraphics graphics) {
        List<PrimedTnt> list = nearby();

        if (list.isEmpty()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();

        if (mc.player == null) {
            return;
        }

        Camera camera = mc.gameRenderer.getMainCamera();

        Vec3 cam = camera instanceof TrackedWaypoint.Camera tracked
                ? tracked.position()
                : mc.player.getEyePosition();

        // Mojang Mappings: rotacja gracza.
        double yaw = Math.toRadians(mc.player.getYRot());
        double pitch = Math.toRadians(mc.player.getXRot());

        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);

        // Wektor patrzenia.
        double fx = -sy * cp;
        double fy = -sp;
        double fz = cy * cp;

        // Wektor w prawo.
        double rx = cy;
        double ry = 0;
        double rz = sy;

        // Wektor do gory.
        double ux = fy * rz - fz * ry;
        double uy = fz * rx - fx * rz;
        double uz = fx * ry - fy * rx;

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        if (h <= 0) {
            return;
        }

        double tanHalf = Math.tan(
                Math.toRadians(mc.options.fov().get()) / 2.0
        );

        double aspect = (double) w / h;

        float partial = mc.getDeltaTracker()
                .getGameTimeDeltaPartialTick(false);

        float size = Math.max(0.5f, getScale() / 2.0f);

        for (PrimedTnt tnt : list) {
            Vec3 pos = tnt.getPosition(partial);

            double dx = pos.x - cam.x;
            double dy = pos.y + tnt.getBbHeight() + 0.5 - cam.y;
            double dz = pos.z - cam.z;

            double z = dx * fx + dy * fy + dz * fz;

            if (z < 0.1) {
                continue;
            }

            double x = dx * rx + dy * ry + dz * rz;
            double y = dx * ux + dy * uy + dz * uz;

            float sx = (float) (
                    w / 2.0 * (1.0 + x / (z * tanHalf * aspect))
            );

            float sy2 = (float) (
                    h / 2.0 * (1.0 - y / (z * tanHalf))
            );

            int fuse = Math.max(0, tnt.getFuse());

            String text = String.format(
                    Locale.ROOT,
                    "%.1fs",
                    fuse / 20.0
            );

            int color = lerp(
                    GREEN,
                    RED,
                    1f - Math.min(1f, fuse / FULL_FUSE)
            );

            int tw = mc.font.width(text);

            graphics.pose().pushMatrix();

            graphics.pose().translate(sx, sy2);
            graphics.pose().scale(size, size);

            graphics.fill(
                    -tw / 2 - 3,
                    -2,
                    tw / 2 + 4,
                    10,
                    Theme.PANEL
            );

            graphics.fill(
                    -tw / 2 - 3,
                    10,
                    tw / 2 + 4,
                    11,
                    color
            );

            graphics.drawString(
                    mc.font,
                    text,
                    -tw / 2,
                    0,
                    color
            );

            graphics.pose().popMatrix();
        }
    }
}
