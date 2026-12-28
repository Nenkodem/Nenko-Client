package pl.nenko.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Testowe emotki (kolo ma 8 miejsc) - uzywac moga tylko wlasciciele kosmetykow. Widza je wszyscy gracze
 * z Nenko Client na tym samym serwerze (przez backend). Ruch, kucniecie albo cios przerywaja.
 */
public final class Emotes {
    public enum Emote {
        WAVE("Wave", 4f), DANCE("Dance", 12f), BREAKDANCE("Breakdance", 10f),
        BACKFLIP("Backflip", 4.5f), PUSHUPS("Push-ups", 10f), HELICOPTER("Helicopter", 8f), FLOSS("Floss", 10f),
        ZOMBIE("Zombie", 10f);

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
    /** Odstep miedzy emotkami (troche ponad sekunde, bo backend odrzuca czestsze niz co sekunde). */
    private static final long COOLDOWN_NANOS = 1_100_000_000L;
    /** Komu poszedl start trwajacej emotki (null = nikomu); tylko im wysylamy stop. */
    private static JsonArray sentTo;

    private record Playing(Emote emote, long startedAt) {
        float time() {
            return (System.nanoTime() - startedAt) / 1.0e9f;
        }
    }

    /** Emotki innych graczy: UUID bez myslnikow -> co i od kiedy. */
    private static final Map<String, Playing> OTHERS = new HashMap<>();

    private Emotes() {
    }

    public static void play(Emote emote) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !CapeManager.ownsSelf()
                || (startedAt != 0 && System.nanoTime() - startedAt < COOLDOWN_NANOS)) {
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
        sentTo = viewers(mc);
        if (sentTo != null) {
            send(emote.name(), sentTo);
        }
    }

    /** Inni gracze z Nenko Client na tym serwerze; null, gdy nie ma komu pokazac (wtedy nic nie wysylamy). */
    private static JsonArray viewers(Minecraft mc) {
        if (mc.getConnection() == null) {
            return null;
        }
        String self = mc.player.getUUID().toString().replace("-", "");
        JsonArray to = new JsonArray();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            String id = Compat.playerUuid(info).replace("-", "");
            if (to.size() < 200 && !id.equals(self) && NenkoNet.isNenko(fromPlain(id))) {
                to.add(id);
            }
        }
        return to.isEmpty() ? null : to;
    }

    /** Wysyla start albo stop (pusty napis) przez backend. */
    private static void send(String emote, JsonArray to) {
        JsonObject message = new JsonObject();
        message.addProperty("t", "emote");
        message.addProperty("e", emote);
        message.add("to", to);
        CallManager.sendEmote(message);
    }

    /** Emotka od innego gracza. */
    static void remote(String uuid, String emote) {
        OTHERS.remove(uuid);
        for (Emote e : Emote.values()) {
            if (e.name().equals(emote) && CapeManager.owns(fromPlain(uuid))) {
                OTHERS.put(uuid, new Playing(e, System.nanoTime()));
            }
        }
    }

    private static java.util.UUID fromPlain(String uuid) {
        return java.util.UUID.fromString(uuid.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5"));
    }

    private static float time() {
        return (System.nanoTime() - startedAt) / 1.0e9f;
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) {
            OTHERS.clear();
        }
        if (current == null) {
            return;
        }
        if (mc.player == null || !mc.player.isAlive() || mc.options.keyAttack.isDown() || mc.player.isShiftKeyDown()
                || time() > current.seconds || moved(mc)) {
            current = null;
            if (sentTo != null) {
                send("", sentTo);
                sentTo = null;
            }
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

    /** Emotka gracza o tym id encji (Twoja albo innego gracza) lub null. */
    private static Playing playing(int entityId) {
        if (current == null && OTHERS.isEmpty()) {
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getId() == entityId) {
            return current == null ? null : new Playing(current, startedAt);
        }
        Entity entity = mc.level == null ? null : mc.level.getEntity(entityId);
        if (!(entity instanceof Player)) {
            return null;
        }
        String key = entity.getUUID().toString().replace("-", "");
        Playing other = OTHERS.get(key);
        if (other != null && other.time() > other.emote().seconds) {
            OTHERS.remove(key);
            return null;
        }
        return other;
    }

    /** Ustawia rece, nogi i glowe; wolane po animacji vanilli. */
    public static void pose(HumanoidModel<?> model, int entityId) {
        Playing p = playing(entityId);
        if (p == null) {
            return;
        }
        float t = p.time();
        switch (p.emote()) {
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
            case BACKFLIP -> {
                float jump = sin((float) Math.PI * flip(t));
                arms(model, -2.8f * jump, 0f, -2.8f * jump, 0f);
                legs(model, -1.3f * jump, -1.3f * jump, 0f);
            }
            case PUSHUPS -> {
                arms(model, -1.57f, 0f, -1.57f, 0f);
                legs(model, 0f, 0f, 0f);
                model.head.xRot = -0.5f;
                model.head.yRot = 0f;
            }
            case HELICOPTER -> {
                arms(model, 0f, 1.57f, 0f, -1.57f);
                legs(model, 0f, 0f, 0.1f);
            }
            case FLOSS -> {
                float side = sin(t * 9f);
                float front = 0.6f * sin(t * 4.5f);
                arms(model, front, 0.8f * side, front, 0.8f * side);
                model.rightLeg.xRot = 0f;
                model.leftLeg.xRot = 0f;
                model.rightLeg.zRot = -0.15f * side;
                model.leftLeg.zRot = -0.15f * side;
            }
            case ZOMBIE -> {
                arms(model, -1.57f + 0.1f * sin(t * 3f), 0f, -1.57f - 0.1f * sin(t * 3f), 0f);
                legs(model, 0.4f * sin(t * 3f), -0.4f * sin(t * 3f), 0f);
                model.head.xRot = 0.3f;
                model.head.yRot = 0.5f * sin(t * 1.5f);
            }
        }
    }

    private static void arms(HumanoidModel<?> model, float rightX, float rightZ, float leftX, float leftZ) {
        model.rightArm.xRot = rightX;
        model.rightArm.yRot = 0f;
        model.rightArm.zRot = rightZ;
        model.leftArm.xRot = leftX;
        model.leftArm.yRot = 0f;
        model.leftArm.zRot = leftZ;
    }

    /** Nogi; rozstaw dodatni = na zewnatrz. */
    private static void legs(HumanoidModel<?> model, float rightX, float leftX, float spread) {
        model.rightLeg.xRot = rightX;
        model.leftLeg.xRot = leftX;
        model.rightLeg.zRot = spread;
        model.leftLeg.zRot = -spread;
    }

    /** Postep salta 0..1 (co 1,5 s jeden skok, miedzy nimi chwila przerwy). */
    private static float flip(float t) {
        return Math.min(1f, (t % 1.5f) / 1.1f);
    }

    /** Ruch calej postaci: podskoki w tancu, krecenie na glowie w breakdance. */
    public static void transform(PoseStack pose, int entityId) {
        Playing p = playing(entityId);
        if (p == null) {
            return;
        }
        float t = p.time();
        if (p.emote() == Emote.DANCE) {
            pose.translate(0f, 0.08f * Math.abs(sin(t * 6f)), 0f);
        } else if (p.emote() == Emote.BREAKDANCE) {
            pose.translate(0f, 0.94f, 0f);
            pose.mulPose(Axis.YP.rotationDegrees((t * 400f) % 360f));
            pose.mulPose(Axis.ZP.rotationDegrees(180f));
            pose.translate(0f, -0.94f, 0f);
        } else if (p.emote() == Emote.BACKFLIP) {
            float f = flip(t);
            pose.translate(0f, 0.94f + 1.1f * sin((float) Math.PI * f), 0f);
            pose.mulPose(Axis.XP.rotationDegrees((360f * f) % 360f));
            pose.translate(0f, -0.94f, 0f);
        } else if (p.emote() == Emote.PUSHUPS) {
            // lezy twarza do ziemi na srodku swojego miejsca, klatka idzie w gore i w dol
            float up = 10f + 18f * (0.5f + 0.5f * sin(t * 4f));
            pose.translate(0f, 0.12f, 0.9f);
            pose.mulPose(Axis.XP.rotationDegrees(up - 90f));
        } else if (p.emote() == Emote.HELICOPTER) {
            pose.translate(0f, 0.6f * Math.min(1f, t) + 0.05f * sin(t * 8f), 0f);
            pose.mulPose(Axis.YP.rotationDegrees((t * 720f) % 360f));
        } else if (p.emote() == Emote.FLOSS) {
            pose.translate(-0.1f * sin(t * 9f), 0f, 0f);
        } else if (p.emote() == Emote.ZOMBIE) {
            pose.mulPose(Axis.ZP.rotationDegrees(6f * sin(t * 3f)));
        }
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }
}
