package pl.nenko.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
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
        BACKFLIP("Backflip", 1.45f), PUSHUPS("Push-ups", 10f), HELICOPTER("Helicopter", 8f), FLOSS("Floss", 10f),
        ZOMBIE("Zombie", 10f), CONFETTI("Confetti", 3f), HEARTS("Hearts", 2.4f), GUITAR("Air guitar", 10f),
        TAKE_THE_L("Take the L", 8f), RAT_DANCE("Rat dance", 8f), DEFAULT_DANCE("Default dance", 14f),
        GRIDDY("Griddy", 12f), SPEED_BOUNCE("Speed bounce", 8f);

        public final String label;
        public final float seconds;

        Emote(String label, float seconds) {
            this.label = label;
            this.seconds = seconds;
        }
    }

    /** Emotka w danym miejscu kola albo null. */
    public static Emote inSlot(int slot) {
        for (Emote e : Emote.values()) {
            if (e.name().equals(ClientSettings.emoteSlots[slot])) {
                return e;
            }
        }
        return null;
    }

    public static boolean equipped(Emote emote) {
        return java.util.Arrays.asList(ClientSettings.emoteSlots).contains(emote.name());
    }

    public static void unequip(Emote emote) {
        for (int i = 0; i < ClientSettings.emoteSlots.length; i++) {
            if (ClientSettings.emoteSlots[i].equals(emote.name())) {
                ClientSettings.emoteSlots[i] = "";
            }
        }
    }

    /** Wklada emotke w wybrane miejsce (to, co tam bylo, wypada z kola). */
    public static void equip(Emote emote, int slot) {
        unequip(emote);
        ClientSettings.emoteSlots[slot] = emote.name();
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
        } else if (mc.player != null && !mc.isPaused()) {
            effects(mc);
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

    private static int effectTicks;

    /** Czasteczki emotek (Twojej i innych graczy), wolane co tick. */
    private static void effects(Minecraft mc) {
        effectTicks++;
        if (current != null) {
            EmoteEffects.tick(mc.level, mc.player, current, time(), effectTicks);
        }
        if (OTHERS.isEmpty()) {
            return;
        }
        for (Player player : mc.level.players()) {
            Playing other = OTHERS.get(player.getUUID().toString().replace("-", ""));
            if (other != null && other.time() <= other.emote().seconds && !player.isInvisible()) {
                EmoteEffects.tick(mc.level, player, other.emote(), other.time(), effectTicks);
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

    /** Trwajaca emotka gracza o tym id encji albo null. */
    public static Emote active(int entityId) {
        Playing p = playing(entityId);
        return p == null ? null : p.emote();
    }

    /** Obroty jednej czesci ciala (radiany). */
    public static final class Part {
        public float x;
        public float y;
        public float z;
    }

    /** Obroty glowy, rak i nog; to samo uzywa gra i podglad w kole emotek. */
    public static final class Limbs {
        public final Part head = new Part();
        public final Part rightArm = new Part();
        public final Part leftArm = new Part();
        public final Part rightLeg = new Part();
        public final Part leftLeg = new Part();
    }

    /** Ruch calej postaci: przesuniecie w blokach i obrot (stopnie) wokol punktu na wysokosci pivot. */
    public record Body(float x, float y, float z, float pivot, float yaw, float roll, float pitch) {
    }

    /** Ustawia rece, nogi i glowe; wolane po animacji vanilli. */
    public static void pose(HumanoidModel<?> model, int entityId) {
        Playing p = playing(entityId);
        if (p == null) {
            return;
        }
        ModelPart[] parts = {model.head, model.rightArm, model.leftArm, model.rightLeg, model.leftLeg};
        Limbs m = new Limbs();
        Part[] values = {m.head, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (int i = 0; i < parts.length; i++) {
            values[i].x = parts[i].xRot;
            values[i].y = parts[i].yRot;
            values[i].z = parts[i].zRot;
        }
        limbs(p.emote(), p.time(), m);
        for (int i = 0; i < parts.length; i++) {
            parts[i].xRot = values[i].x;
            parts[i].yRot = values[i].y;
            parts[i].zRot = values[i].z;
        }
    }

    public static void limbs(Emote emote, float t, Limbs m) {
        switch (emote) {
            case WAVE -> {
                m.rightArm.x = 0f;
                m.rightArm.y = 0f;
                m.rightArm.z = 2.5f + 0.4f * sin(t * 9f);
            }
            case DANCE -> {
                float s = sin(t * 6f);
                m.rightArm.x = -0.3f * s;
                m.leftArm.x = 0.3f * s;
                m.rightArm.y = 0f;
                m.leftArm.y = 0f;
                m.rightArm.z = 1.6f + 1.1f * s;
                m.leftArm.z = -1.6f + 1.1f * s;
                m.rightLeg.x = -0.6f * Math.max(0f, s);
                m.leftLeg.x = -0.6f * Math.max(0f, -s);
                m.rightLeg.z = 0.2f * Math.max(0f, s);
                m.leftLeg.z = -0.2f * Math.max(0f, -s);
                m.head.y += 0.35f * s;
            }
            case BREAKDANCE -> {
                // cala postac jest odwrocona (patrz transform): rece "w gore" opieraja sie o ziemie
                m.rightArm.x = 0f;
                m.leftArm.x = 0f;
                m.rightArm.y = 0f;
                m.leftArm.y = 0f;
                m.rightArm.z = 2.8f;
                m.leftArm.z = -2.8f;
                m.rightLeg.x = 0.6f * sin(t * 5f);
                m.leftLeg.x = -0.6f * sin(t * 5f);
                m.rightLeg.z = 0.8f + 0.35f * sin(t * 4f);
                m.leftLeg.z = -0.8f - 0.35f * sin(t * 4f);
            }
            case BACKFLIP -> {
                float jump = sin((float) Math.PI * flip(t));
                arms(m, -2.8f * jump, 0f, -2.8f * jump, 0f);
                legs(m, -1.3f * jump, -1.3f * jump, 0f);
            }
            case PUSHUPS -> {
                // dlonie zostaja na ziemi: przy zejsciu w dol rece rozchodza sie na boki (jak zgiete lokcie)
                float incline = pushupIncline(t);
                float cos = (float) Math.cos(incline);
                float shoulder = PUSHUP_FEET + 1.376f * sin(incline);
                float reach = (shoulder / 0.625f - sin(incline) * sin(incline)) / (cos * cos);
                float out = (float) Math.acos(Math.max(-1f, Math.min(1f, reach)));
                float forward = -((float) Math.PI / 2f - incline);
                arms(m, forward, 0f, forward, 0f);
                m.rightArm.y = out;
                m.leftArm.y = -out;
                legs(m, 0f, 0f, 0.06f);
                m.head.x = -0.9f;
                m.head.y = 0f;
            }
            case HELICOPTER -> {
                arms(m, 0f, 1.57f, 0f, -1.57f);
                legs(m, 0f, 0f, 0.1f);
            }
            case FLOSS -> {
                float side = sin(t * 9f);
                float front = 0.6f * sin(t * 4.5f);
                arms(m, front, 0.8f * side, front, 0.8f * side);
                m.rightLeg.x = 0f;
                m.leftLeg.x = 0f;
                m.rightLeg.z = -0.15f * side;
                m.leftLeg.z = -0.15f * side;
            }
            case ZOMBIE -> {
                arms(m, -1.57f + 0.1f * sin(t * 3f), 0f, -1.57f - 0.1f * sin(t * 3f), 0f);
                legs(m, 0.4f * sin(t * 3f), -0.4f * sin(t * 3f), 0f);
                m.head.x = 0.3f;
                m.head.y = 0.5f * sin(t * 1.5f);
            }
            case CONFETTI -> {
                // raz: tuba w gore, chwila celowania (drzy), strzal z mocnym odrzutem, druga reka wiwatuje
                float up = Math.min(1f, t / 0.3f);
                float shake = t > 0.3f && t < CONFETTI_SHOT ? 0.06f * sin(t * 60f) : 0f;
                float kick = recoil(t);
                float cheer = Math.max(0f, Math.min(1f, (t - CONFETTI_SHOT - 0.2f) / 0.25f));
                arms(m, -2.85f * up + 0.8f * kick, 0.12f * up + shake, -2.6f * cheer, -0.7f * cheer);
                legs(m, -0.25f * kick, 0.25f * kick, 0.12f * up);
                m.head.x = -0.45f * up + 0.2f * kick;
            }
            case HEARTS -> {
                // jeden buziak: dlon do ust, potem wyciagnieta przed siebie
                float out = Math.max(0f, Math.min(1f, (t - 0.8f) / 0.35f));
                float lift = Math.min(1f, t / 0.3f);
                arms(m, (-2.1f + 0.6f * out) * lift, 0f, 0.1f, -0.15f);
                m.rightArm.y = -0.5f * (1f - out) * lift;
                m.head.x = 0.1f - 0.2f * out;
                m.head.z = 0.15f * lift;
            }
            case GUITAR -> {
                arms(m, -0.6f + 0.3f * sin(t * 18f), 0f, -1.1f, -0.25f);
                m.rightArm.y = -0.7f;
                m.leftArm.y = 0.7f;
                legs(m, 0f, 0f, 0.22f);
                m.head.x = 0.25f + 0.2f * sin(t * 9f);
                m.head.y = 0f;
            }
            case TAKE_THE_L -> {
                // "L" przy czole, druga reka na biodrze, wysokie wykopy na boki na zmiane
                float s = lKick(t);
                float right = clamp(-s * 1.7f);
                float left = clamp(s * 1.7f);
                arms(m, -2.45f, 0f, 0.15f, -0.5f);
                m.rightArm.y = -0.6f;
                // miedzy wykopami podskok z ugietymi nogami
                float air = clamp(1f - Math.abs(s) * 1.7f);
                legs(m, -0.3f * right - 0.55f * air, -0.3f * left - 0.55f * air, 0f);
                m.rightLeg.z = 1.45f * right + 0.15f * air;
                m.leftLeg.z = -1.45f * left - 0.15f * air;
                m.head.z = 0f;
            }
            case RAT_DANCE -> ratDance(t, m);
            case DEFAULT_DANCE -> defaultDance(t, m);
            case GRIDDY -> griddy(t, m);
            case SPEED_BOUNCE -> {
                // niski szeroki rozkrok: najpierw piesci pompuja przed klata, potem przedramiona na drugi bark
                float s = sin(t * 9f);
                legs(m, -0.15f, -0.15f, 0.4f);
                if (t % 4f < 2f) {
                    arms(m, -1.25f + 0.35f * s, 0f, -1.25f + 0.35f * s, 0f);
                    m.rightArm.y = -0.35f;
                    m.leftArm.y = 0.35f;
                } else {
                    float side = sin(t * 4.5f);
                    arms(m, -1.6f, 0f, -1.6f, 0f);
                    m.rightArm.y = -0.3f - 0.6f * side;
                    m.leftArm.y = 0.3f - 0.6f * side;
                }
                m.head.x = 0.15f * Math.abs(s);
            }
        }
    }

    /** Taniec szczura: nogi razem/osobno i obrot, potem krzyzowanie nog, na koniec przytupy. */
    private static void ratDance(float t, Limbs m) {
        float s = sin(t * 11f);
        float in = 0.5f + 0.5f * s;
        arms(m, -1.35f, 0f, -1.35f, 0f);
        m.rightArm.y = -0.6f * in + 0.35f * (1f - in);
        m.leftArm.y = -m.rightArm.y;
        float part = t % 8f;
        if (part < 3f) {
            legs(m, 0f, 0f, 0.45f * in);
        } else if (part < 6f) {
            legs(m, -0.25f * s, 0.25f * s, 0.4f * s);
        } else {
            legs(m, -0.8f * Math.max(0f, s), -0.8f * Math.max(0f, -s), 0.05f);
        }
        m.head.x = 0.1f;
        m.head.z = 0.2f * sin(t * 5.5f);
    }

    /** Griddy: stukanie pietami, rece rozkladane na boki i zamachy w dol, co 6 s lokcie w gore i "okulary". */
    private static void griddy(float t, Limbs m) {
        float beat = sin(t * 7.4f);
        legs(m, -0.6f * Math.max(0f, beat), -0.6f * Math.max(0f, -beat), 0.08f);
        float out = 0.5f + 0.5f * (float) Math.cos((t - 0.3f) * 7.4f);
        float x = 0.25f * out - 0.75f * (1f - out);
        float yaw = -0.6f * (1f - out);
        float z = 1.15f * out;
        float cycle = t % 6f;
        // plynne wejscie i wyjscie z figur
        float wings = clamp((cycle - 2.6f) / 0.15f) * clamp((3.2f - cycle) / 0.15f);
        float glasses = clamp((cycle - 3.05f) / 0.2f) * clamp((4f - cycle) / 0.2f);
        x = mix(mix(x, -0.3f, wings), -2.4f, glasses);
        yaw = mix(mix(yaw, 0f, wings), -0.42f, glasses);
        z = mix(mix(z, 1.85f, wings), 0f, glasses);
        arms(m, x, z, x, -z);
        m.rightArm.y = yaw;
        m.leftArm.y = -yaw;
        m.head.x = 0.12f * (1f - glasses);
        m.head.y = 0f;
    }

    /** Klatki domyslnego tanca: czas, prawa reka x y z, lewa reka x y z. */
    private static final float[][] DEFAULT_ARMS = {
            {0f, 0f, 0f, 0.15f, 0f, 0f, -0.15f},
            {0.12f, -0.2f, 0f, 0.9f, -0.2f, 0f, -0.9f},
            {0.25f, -1.1f, -0.7f, 0f, -1.1f, 0.7f, 0f},
            {0.45f, -1.9f, 0.6f, 0f, -1.9f, 0.5f, 0f},
            {0.65f, -2.1f, -0.3f, 0f, -1.8f, 0.9f, 0f},
            {0.9f, -0.8f, -0.4f, 0f, -0.8f, 0.4f, 0f},
            {1.85f, -0.8f, -0.4f, 0f, -0.8f, 0.4f, 0f},
            {2f, 0f, 0f, 1.5f, 0f, 0f, -1.5f},
            {2.2f, 0f, 0f, 1.5f, 0f, 0f, -1.5f},
            {2.35f, -1.3f, -0.5f, 0f, -1.3f, 0.5f, 0f},
            {2.6f, -0.2f, 0f, 2.6f, -0.2f, 0f, -2.6f},
            {2.85f, -0.2f, 0f, 2.6f, -0.2f, 0f, -2.6f},
            {3f, -0.6f, -0.2f, 0.25f, -0.6f, 0.2f, -0.25f},
            {4.05f, -0.6f, -0.2f, 0.25f, -0.6f, 0.2f, -0.25f},
            {4.2f, -0.1f, 0f, 0.35f, -1.35f, 0.9f, 0f},
            {4.9f, -0.1f, 0f, 0.35f, -1.35f, 0.9f, 0f},
            {5.05f, -1.57f, 0f, 0f, -0.1f, 0f, -0.5f},
            {5.55f, -1.57f, 0f, 0f, -0.1f, 0f, -0.5f},
            {5.75f, -1f, -0.95f, 0f, -0.9f, 0.95f, 0f},
            {6.55f, -1f, -0.95f, 0f, -0.9f, 0.95f, 0f},
            {6.9f, 0f, 0f, 0.15f, 0f, 0f, -0.15f},
            {7f, 0f, 0f, 0.15f, 0f, 0f, -0.15f}};

    /** Czy w tej chwili domyslnego tanca sa podskoki na zmiane z noga na noge. */
    private static boolean hopping(float c) {
        return (c > 0.3f && c < 1.9f) || (c > 2.5f && c < 5.7f);
    }

    private static void defaultDance(float t, Limbs m) {
        float c = t % 7f;
        int i = 1;
        while (i < DEFAULT_ARMS.length - 1 && DEFAULT_ARMS[i][0] < c) {
            i++;
        }
        float[] a = DEFAULT_ARMS[i - 1];
        float[] b = DEFAULT_ARMS[i];
        float f = clamp((c - a[0]) / (b[0] - a[0]));
        arms(m, mix(a[1], b[1], f), mix(a[3], b[3], f), mix(a[4], b[4], f), mix(a[6], b[6], f));
        m.rightArm.y = mix(a[2], b[2], f);
        m.leftArm.y = mix(a[5], b[5], f);
        float s = sin(c * 10.5f);
        // rece pracuja przy dwoch biegach w miejscu
        if ((c > 0.9f && c < 1.85f) || (c > 3f && c < 4.05f)) {
            m.rightArm.x += 0.35f * s;
            m.leftArm.x -= 0.35f * s;
        }
        if (c > 1.9f && c < 2.5f) {
            legs(m, -0.15f, -0.15f, 0.45f);
        } else if (hopping(c)) {
            legs(m, -0.95f * Math.max(0f, s), -0.95f * Math.max(0f, -s), 0.06f);
        } else {
            legs(m, 0f, 0f, 0.08f);
        }
        m.head.y = c > 5.75f && c < 6.55f ? 0f : 0.15f * sin(c * 5f);
    }

    /** Rytm wykopow w Take the L: jeden pelny cykl (lewa i prawa noga) co 0,8 s. */
    private static float lKick(float t) {
        return sin(t * (float) (Math.PI * 2 / 0.8));
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

    private static float mix(float a, float b, float f) {
        return a + (b - a) * f;
    }

    /** Chwila strzalu z tuby. */
    public static final float CONFETTI_SHOT = 0.8f;
    private static final float PUSHUP_FEET = 0.125f;

    /** Odrzut po strzale: 0..1 i z powrotem. */
    private static float recoil(float t) {
        float a = (t - CONFETTI_SHOT) / 0.35f;
        return a > 0f && a < 1f ? sin(a * (float) Math.PI) : 0f;
    }

    /** Nachylenie ciala w pompce (radiany od poziomu): od tuz nad ziemia do wyprostowanych rak. */
    private static float pushupIncline(float t) {
        float up = 0.5f + 0.5f * sin(t * 4f);
        return (float) Math.toRadians(7f + 14.3f * up);
    }

    private static void arms(Limbs m, float rightX, float rightZ, float leftX, float leftZ) {
        m.rightArm.x = rightX;
        m.rightArm.y = 0f;
        m.rightArm.z = rightZ;
        m.leftArm.x = leftX;
        m.leftArm.y = 0f;
        m.leftArm.z = leftZ;
    }

    /** Nogi; rozstaw dodatni = na zewnatrz. */
    private static void legs(Limbs m, float rightX, float leftX, float spread) {
        m.rightLeg.x = rightX;
        m.leftLeg.x = leftX;
        m.rightLeg.z = spread;
        m.leftLeg.z = -spread;
    }

    /** Postep salta 0..1 (co 1,5 s jeden skok, miedzy nimi chwila przerwy). */
    private static float flip(float t) {
        return Math.min(1f, (t % 1.5f) / 1.1f);
    }

    public static Body body(Emote emote, float t) {
        return switch (emote) {
            case DANCE -> new Body(0f, 0.08f * Math.abs(sin(t * 6f)), 0f, 0f, 0f, 0f, 0f);
            case BREAKDANCE -> new Body(0f, 0f, 0f, 0.94f, (t * 400f) % 360f, 180f, 0f);
            case BACKFLIP -> new Body(0f, 1.1f * sin((float) Math.PI * flip(t)), 0f, 0.94f, 0f, 0f, (360f * flip(t)) % 360f);
            // lezy twarza do ziemi na srodku swojego miejsca, klatka idzie w gore i w dol
            case PUSHUPS -> new Body(0f, PUSHUP_FEET, 0.9f, 0f, 0f, 0f, (float) Math.toDegrees(pushupIncline(t)) - 90f);
            case HELICOPTER -> new Body(0f, 0.6f * Math.min(1f, t) + 0.05f * sin(t * 8f), 0f, 0f, (t * 720f) % 360f, 0f, 0f);
            case FLOSS -> new Body(-0.1f * sin(t * 9f), 0f, 0f, 0f, 0f, 0f, 0f);
            case ZOMBIE -> new Body(0f, 0f, 0f, 0f, 0f, 6f * sin(t * 3f), 0f);
            case CONFETTI -> new Body(0f, 0.15f * recoil(t - 0.05f), 0f, 0f, 0f, 0f, 0f);
            case TAKE_THE_L -> new Body(0f, 0.22f * clamp(1f - Math.abs(lKick(t)) * 1.5f), 0f, 0f, 0f, -7f * lKick(t), 0f);
            // pod koniec pierwszej czesci pelny obrot
            case RAT_DANCE -> new Body(0f, 0.1f * Math.abs(sin(t * 11f)), 0f, 0f,
                    360f * Math.max(0f, Math.min(1f, (t % 8f - 2.3f) / 0.7f)), 0f, 0f);
            case DEFAULT_DANCE -> {
                float c = t % 7f;
                yield new Body(0f, c > 1.9f && c < 2.5f ? -0.08f : hopping(c) ? 0.1f * Math.abs(sin(c * 10.5f)) : 0f,
                        0f, 0f, 0f, 0f, 0f);
            }
            case GRIDDY -> new Body(0f, 0.07f * Math.abs(sin(t * 7.4f)), 0f, 0f, 8f * sin(t * 3.7f), 0f, -7f);
            case SPEED_BOUNCE -> new Body(0f, -0.14f * Math.abs(sin(t * 9f)), 0f, 0f, 0f, 0f, 0f);
            case GUITAR -> new Body(0f, 0f, 0f, 0f, 0f, 4f * sin(t * 4.5f), 0f);
            default -> new Body(0f, 0f, 0f, 0f, 0f, 0f, 0f);
        };
    }

    public static void transform(PoseStack pose, int entityId) {
        Playing p = playing(entityId);
        if (p == null) {
            return;
        }
        Body b = body(p.emote(), p.time());
        pose.translate(b.x(), b.y() + b.pivot(), b.z());
        pose.mulPose(Axis.YP.rotationDegrees(b.yaw()));
        pose.mulPose(Axis.ZP.rotationDegrees(b.roll()));
        pose.mulPose(Axis.XP.rotationDegrees(b.pitch()));
        pose.translate(0f, -b.pivot(), 0f);
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }
}
