package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import pl.nenko.client.Emotes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Maly podglad emotki ze skinem gracza. Model 3D skladany z samych blitow (kazda sciana to prostokat
 * skina pod przeksztalceniem afinicznym), wiec wyglada tak samo na wszystkich wersjach.
 */
public final class EmotePreview {
    private record Face(float m00, float m01, float m10, float m11, float tx, float ty,
                        int u, int v, int w, int h, float depth) {
    }

    private EmotePreview() {
    }

    /** Postac stoi stopami w punkcie (cx, feet); scale = piksele na blok. */
    public static void draw(GuiGraphics graphics, Emotes.Emote emote, float time, float cx, float feet, float scale) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        Identifier skin = mc.player.getSkin().body().texturePath();
        boolean slim = mc.player.getSkin().model().toString().equalsIgnoreCase("slim");
        Emotes.Limbs limbs = new Emotes.Limbs();
        Emotes.limbs(emote, time, limbs);
        Emotes.Body body = Emotes.body(emote, time);
        // lekko z boku, zeby bylo widac glebie; pompki prawie z profilu
        float view = emote == Emotes.Emote.PUSHUPS ? 70f : emote == Emotes.Emote.ZOMBIE ? 50f : 20f;
        Matrix4f world = new Matrix4f()
                .rotateY(rad(view))
                .translate(body.x(), body.y() + body.pivot(), body.z())
                .rotateY(rad(body.yaw()))
                .rotateZ(rad(body.roll()))
                .rotateX(rad(body.pitch()))
                .translate(0f, -body.pivot(), 0f)
                .scale(-1f, -1f, 1f)
                .translate(0f, -1.501f, 0f)
                .scale(1f / 16f);
        int arm = slim ? 3 : 4;
        List<Face> faces = new ArrayList<>(72);
        part(faces, world, limbs.head, 0f, 0f, -4f, -8f, -4f, 8, 8, 8, 0, 0, 32, 0, 0.5f, cx, feet, scale);
        part(faces, world, new Emotes.Part(), 0f, 0f, -4f, 0f, -2f, 8, 12, 4, 16, 16, 16, 32, 0.25f, cx, feet, scale);
        part(faces, world, limbs.rightArm, -5f, 2f, slim ? -2f : -3f, -2f, -2f, arm, 12, 4, 40, 16, 40, 32, 0.25f, cx, feet, scale);
        part(faces, world, limbs.leftArm, 5f, 2f, -1f, -2f, -2f, arm, 12, 4, 32, 48, 48, 48, 0.25f, cx, feet, scale);
        part(faces, world, limbs.rightLeg, -1.9f, 12f, -2f, 0f, -2f, 4, 12, 4, 0, 16, 0, 32, 0.25f, cx, feet, scale);
        part(faces, world, limbs.leftLeg, 1.9f, 12f, -2f, 0f, -2f, 4, 12, 4, 16, 48, 0, 48, 0.25f, cx, feet, scale);
        // od najdalszej do najblizszej
        faces.sort(Comparator.comparingDouble((Face f) -> -f.depth()));
        for (Face f : faces) {
            graphics.pose().pushMatrix();
            graphics.pose().mul(new org.joml.Matrix3x2f(f.m00(), f.m01(), f.m10(), f.m11(), f.tx(), f.ty()));
            graphics.blit(RenderPipelines.GUI_TEXTURED, skin, 0, 0, (float) f.u(), (float) f.v(), f.w(), f.h(), f.w(), f.h(), 64, 64);
            graphics.pose().popMatrix();
        }
    }

    private static float rad(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    /** Pudelko czesci ciala (piksele modelu, y w dol, przod = -z) i jego druga warstwa. */
    private static void part(List<Face> out, Matrix4f world, Emotes.Part rot, float px, float py,
                             float x, float y, float z, int w, int h, int d, int u, int v, int ou, int ov, float grow,
                             float cx, float feet, float scale) {
        Matrix4f m = new Matrix4f(world).translate(px, py, 0f).rotateZ(rot.z).rotateY(rot.y).rotateX(rot.x);
        for (int layer = 0; layer < 2; layer++) {
            float g = layer == 0 ? 0f : grow;
            int tu = layer == 0 ? u : ou;
            int tv = layer == 0 ? v : ov;
            float x0 = x - g;
            float x1 = x + w + g;
            float y0 = y - g;
            float y1 = y + h + g;
            float z0 = z - g;
            float z1 = z + d + g;
            // rog tekstury, koniec osi u, koniec osi v
            face(out, m, x0, y0, z0, x1, y0, z0, x0, y1, z0, tu + d, tv + d, w, h, cx, feet, scale);
            face(out, m, x1, y0, z1, x0, y0, z1, x1, y1, z1, tu + d + w + d, tv + d, w, h, cx, feet, scale);
            face(out, m, x0, y0, z1, x0, y0, z0, x0, y1, z1, tu, tv + d, d, h, cx, feet, scale);
            face(out, m, x1, y0, z0, x1, y0, z1, x1, y1, z0, tu + d + w, tv + d, d, h, cx, feet, scale);
            face(out, m, x0, y0, z1, x1, y0, z1, x0, y0, z0, tu + d, tv, w, d, cx, feet, scale);
            face(out, m, x0, y1, z0, x1, y1, z0, x0, y1, z1, tu + d + w, tv, w, d, cx, feet, scale);
        }
    }

    private static void face(List<Face> out, Matrix4f m, float ax, float ay, float az, float bx, float by, float bz,
                             float cx0, float cy0, float cz0, int u, int v, int w, int h,
                             float cx, float feet, float scale) {
        Vector3f o = m.transformPosition(new Vector3f(ax, ay, az));
        Vector3f a = m.transformPosition(new Vector3f(bx, by, bz));
        Vector3f b = m.transformPosition(new Vector3f(cx0, cy0, cz0));
        // ekran: patrzymy od przodu, wiec x i y swiata sa odwrocone
        float ux = -(a.x - o.x) * scale / w;
        float uy = -(a.y - o.y) * scale / w;
        float vx = -(b.x - o.x) * scale / h;
        float vy = -(b.y - o.y) * scale / h;
        if (ux * vy - uy * vx <= 0.001f) {
            return; // sciana od tylu
        }
        out.add(new Face(ux, uy, vx, vy, cx - o.x * scale, feet - o.y * scale, u, v, w, h, (a.z + b.z) / 2f));
    }
}
