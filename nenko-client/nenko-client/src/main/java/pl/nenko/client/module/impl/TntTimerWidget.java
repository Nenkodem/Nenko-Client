package pl.nenko.client.module.impl;

import net.minecraft.client.Camera;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.TrackedWaypoint;
import net.minecraft.world.entity.item.PrimedTnt;
import pl.nenko.client.Theme;

import java.util.List;
import java.util.Locale;

/**
 * Pokazuje, ile zostalo do wybuchu najblizszego odpalonego TNT w poblizu gracza.
 * Kolor zmienia sie plynnie z zielonego na czerwony, im blizej wybuchu.
 */
public class TntTimerWidget extends TextWidget {
    private static final double RANGE = 64.0;
    /** Domyslny lont TNT w tickach (4 sekundy). */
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

    /** Na HUD w grze nie rysujemy stalego okienka - licznik pojawia sie nad TNT (renderWorld). */
    @Override
    public boolean shouldRender() {
        return false;
    }

    /** Rysuje licznik nad kazdym odpalonym TNT (rzutuje pozycje TNT ze swiata na ekran). */
    public void renderWorld(GuiGraphics graphics) {
        List<PrimedTnt> list = nearby();
        if (list.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cam = camera instanceof TrackedWaypoint.Camera tracked
                ? tracked.position()
                : mc.player.getEyePosition();
        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float camYaw;
        float camPitch;
        if (FreelookModule.isActive()) {
            camYaw = FreelookModule.getYaw();
            camPitch = FreelookModule.getPitch();
        } else {
            camYaw = mc.player.getViewYRot(partialTick);
            camPitch = mc.player.getViewXRot(partialTick);
            if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT) {
                camYaw += 180.0f;
                camPitch = -camPitch;
            }
        }
        double yaw = Math.toRadians(camYaw);
        double pitch = Math.toRadians(camPitch);
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        // wektory kamery: do przodu, w prawo, w gore
        double fx = -sy * cp, fy = -sp, fz = cy * cp;
        double rx = -cy, ry = 0, rz = -sy;
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double aspect = (double) w / h;
        float partial = partialTick;
        float size = Math.max(0.5f, getScale() / 2.0f);

        for (PrimedTnt tnt : list) {
            Vec3 pos = tnt.getPosition(partial);
            double dx = pos.x - cam.x;
            double dy = pos.y + tnt.getBbHeight() + 0.5 - cam.y;
            double dz = pos.z - cam.z;
            double z = dx * fx + dy * fy + dz * fz;
            if (z < 0.1) {
                continue; // za plecami
            }
            double x = dx * rx + dy * ry + dz * rz;
            double y = dx * ux + dy * uy + dz * uz;
            float sx = (float) (w / 2.0 * (1.0 + x / (z * tanHalf * aspect)));
            float sy2 = (float) (h / 2.0 * (1.0 - y / (z * tanHalf)));

            int fuse = Math.max(0, tnt.getFuse());
            String text = String.format(Locale.ROOT, "%.1fs", fuse / 20.0);
            int color = lerp(GREEN, RED, 1f - Math.min(1f, fuse / FULL_FUSE));
            int tw = mc.font.width(text);

            graphics.pose().pushMatrix();
            graphics.pose().translate(sx, sy2);
            graphics.pose().scale(size, size);
            graphics.fill(-tw / 2 - 3, -2, tw / 2 + 4, 10, Theme.PANEL);
            graphics.fill(-tw / 2 - 3, 10, tw / 2 + 4, 11, color);
            graphics.drawString(mc.font, text, -tw / 2, 0, color);
            graphics.pose().popMatrix();
        }
    }
}
