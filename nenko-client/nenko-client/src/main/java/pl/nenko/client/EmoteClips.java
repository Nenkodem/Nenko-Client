package pl.nenko.client;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Ruch zdjety klatka po klatce z nagran (assets/nenkoclient/emotes/*.txt, 20 klatek na sekunde).
 * Klatka: obrot ciala yaw/roll/pitch (stopnie), x, y (bloki), obrot glowy yaw/pitch, a potem kierunki
 * w pikselach modelu: ramie i przedramie prawe, lewe, udo i lydka prawa, lewa.
 */
final class EmoteClips {
    private static final float FPS = 20f;
    private static final Map<String, float[][]> CLIPS = new HashMap<>();

    private EmoteClips() {
    }

    private static float[][] clip(String name) {
        return CLIPS.computeIfAbsent(name, EmoteClips::load);
    }

    private static float[][] load(String name) {
        List<float[]> frames = new ArrayList<>();
        try (InputStream in = EmoteClips.class.getResourceAsStream("/assets/nenkoclient/emotes/" + name + ".txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] parts = line.trim().split(" ");
                if (parts.length < 31) {
                    continue;
                }
                float[] frame = new float[31];
                for (int i = 0; i < 31; i++) {
                    frame[i] = Float.parseFloat(parts[i]);
                }
                frames.add(frame);
            }
        } catch (Exception ignored) {
            // bez pliku postac po prostu stoi
        }
        if (frames.isEmpty()) {
            float[] still = new float[31];
            for (int i = 8; i < 31; i += 3) {
                still[i] = 1f;
            }
            frames.add(still);
        }
        return frames.toArray(new float[0][]);
    }

    /** Klatka w chwili t (w petli, plynnie miedzy klatkami). */
    private static float[] sample(String name, float t) {
        float[][] frames = clip(name);
        float at = Math.max(0f, t) * FPS % frames.length;
        int i = (int) at;
        float f = at - i;
        float[] a = frames[i % frames.length];
        float[] b = frames[(i + 1) % frames.length];
        float[] out = new float[31];
        for (int k = 0; k < 31; k++) {
            out[k] = a[k] + (b[k] - a[k]) * f;
        }
        return out;
    }

    static void limbs(String name, float t, Emotes.Limbs m) {
        float[] f = sample(name, t);
        m.bent = true;
        m.head.y = f[5];
        m.head.x = f[6];
        m.head.z = 0f;
        limb(f, 7, m.rightArm, m.rightForearm);
        limb(f, 13, m.leftArm, m.leftForearm);
        limb(f, 19, m.rightLeg, m.rightShin);
        limb(f, 25, m.leftLeg, m.leftShin);
    }

    /** Kierunki obu czesci konczyny zamienia na obroty (dolna liczona wzgledem gornej). */
    private static void limb(float[] f, int at, Emotes.Part upper, Emotes.Part lower) {
        float[] u = unit(f[at], f[at + 1], f[at + 2]);
        upper.x = (float) Math.asin(u[2]);
        upper.y = 0f;
        upper.z = (float) Math.atan2(-u[0], u[1]);
        float[] l = unit(f[at + 3], f[at + 4], f[at + 5]);
        float cz = (float) Math.cos(upper.z);
        float sz = (float) Math.sin(upper.z);
        float cx = (float) Math.cos(upper.x);
        float sx = (float) Math.sin(upper.x);
        // odwrotnosc Rz * Rx
        float x = cz * l[0] + sz * l[1];
        float y = -sz * l[0] + cz * l[1];
        float yy = cx * y + sx * l[2];
        float z = -sx * y + cx * l[2];
        lower.x = (float) Math.asin(Math.max(-1f, Math.min(1f, z)));
        lower.y = 0f;
        lower.z = (float) Math.atan2(-x, yy);
    }

    private static float[] unit(float x, float y, float z) {
        float length = (float) Math.sqrt(x * x + y * y + z * z);
        return length < 1.0e-4f ? new float[] {0f, 1f, 0f} : new float[] {x / length, y / length, z / length};
    }

    static Emotes.Body body(String name, float t) {
        float[] f = sample(name, t);
        return new Emotes.Body(f[3], f[4], 0f, 0.75f, f[0], f[1], f[2]);
    }
}
