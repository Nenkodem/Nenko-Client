package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;

/**
 * Testowe emotki (machanie, taniec, breakdance) - tylko dla wlascicieli kosmetykow. Animacja jest lokalna:
 * widzisz ja u siebie (kamera z przodu), inni gracze jej jeszcze nie widza. Ruch, kucniecie albo cios przerywaja.
 */
public final class Emotes {
    public enum Emote {
        WAVE("Wave", 4f), DANCE("Dance", 12f), BREAKDANCE("Breakdance", 10f);

        public final String label;
        private final float seconds;

        Emote(String label, float seconds) {
            this.label = label;
            this.seconds = seconds;
        }
    }

    private static Emote current;
    private static long startedAt;
    private static double x;
    private static double y;
    private static double z;
    private static CameraType cameraBefore;

    private Emotes() {
    }

    public static void play(Emote emote) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !CapeManager.ownsSelf()) {
            return;
        }
        if (current == null) {
            cameraBefore = mc.options.getCameraType();
        }
        current = emote;
        startedAt = System.nanoTime();
        x = mc.player.getX();
        y = mc.player.getY();
        z = mc.player.getZ();
        mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
    }

    private static float time() {
        return (System.nanoTime() - startedAt) / 1.0e9f;
    }

    public static void tick(Minecraft mc) {
        if (current == null) {
            return;
        }
        if (mc.player == null || !mc.player.isAlive() || mc.options.keyAttack.isDown() || mc.player.isShiftKeyDown()
                || time() > current.seconds || moved(mc)) {
            current = null;
            if (mc.options.getCameraType() == CameraType.THIRD_PERSON_FRONT && cameraBefore != null) {
                mc.options.setCameraType(cameraBefore);
            }
        }
    }

    private static boolean moved(Minecraft mc) {
        double dx = mc.player.getX() - x;
        double dy = mc.player.getY() - y;
        double dz = mc.player.getZ() - z;
        return dx * dx + dy * dy + dz * dz > 0.04;
    }

    /** Czy gracz o tym id encji wykonuje teraz emotke (na razie tylko Ty). */
    private static boolean plays(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        return current != null && mc.player != null && mc.player.getId() == entityId;
    }

    /** Ustawia rece, nogi i glowe; wolane po animacji vanilli. */
    public static void pose(HumanoidModel<?> model, int entityId) {
        if (!plays(entityId)) {
            return;
        }
        float t = time();
        switch (current) {
            case WAVE -> {
                model.rightArm.xRot = 0f;
                model.rightArm.yRot = 0f;
                model.rightArm.zRot = 2.5f + 0.4f * sin(t * 9f);
            }
            case DANCE -> {
                float s = sin(t * 6f);
                model.rightArm.xRot = -0.3f * s;
                model.leftArm.xRot = 0.3f * s;
                model.rightArm.yRot = 0f;
                model.leftArm.yRot = 0f;
                model.rightArm.zRot = 1.6f + 1.1f * s;
                model.leftArm.zRot = -1.6f + 1.1f * s;
                model.rightLeg.xRot = -0.6f * Math.max(0f, s);
                model.leftLeg.xRot = -0.6f * Math.max(0f, -s);
                model.rightLeg.zRot = 0.2f * Math.max(0f, s);
                model.leftLeg.zRot = -0.2f * Math.max(0f, -s);
                model.head.yRot += 0.35f * s;
            }
            case BREAKDANCE -> {
                // cala postac jest odwrocona (patrz transform): rece "w gore" opieraja sie o ziemie
                model.rightArm.xRot = 0f;
                model.leftArm.xRot = 0f;
                model.rightArm.yRot = 0f;
                model.leftArm.yRot = 0f;
                model.rightArm.zRot = 2.8f;
                model.leftArm.zRot = -2.8f;
                model.rightLeg.xRot = 0.6f * sin(t * 5f);
                model.leftLeg.xRot = -0.6f * sin(t * 5f);
                model.rightLeg.zRot = 0.8f + 0.35f * sin(t * 4f);
                model.leftLeg.zRot = -0.8f - 0.35f * sin(t * 4f);
            }
        }
    }

    /** Ruch calej postaci: podskoki w tancu, krecenie na glowie w breakdance. */
    public static void transform(PoseStack pose, int entityId) {
        if (!plays(entityId)) {
            return;
        }
        float t = time();
        if (current == Emote.DANCE) {
            pose.translate(0f, 0.08f * Math.abs(sin(t * 6f)), 0f);
        } else if (current == Emote.BREAKDANCE) {
            pose.translate(0f, 0.94f, 0f);
            pose.mulPose(Axis.YP.rotationDegrees((t * 400f) % 360f));
            pose.mulPose(Axis.ZP.rotationDegrees(180f));
            pose.translate(0f, -0.94f, 0f);
        }
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }
}
