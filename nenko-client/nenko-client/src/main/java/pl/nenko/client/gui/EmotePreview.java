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
 * Maly podglad skina gracza (emotka albo peleryna od tylu). Model 3D skladany z samych blitow (kazda sciana to prostokat
 * skina pod przeksztalceniem afinicznym), wiec wyglada tak samo na wszystkich wersjach.
 */
public final class EmotePreview {
    private record Face(float m00, float m01, float m10, float m11, float tx, float ty,
                        int u, int v, int w, int h, float depth, boolean prop) {
    }

    private static final Identifier CAPE = Identifier.fromNamespaceAndPath("nenkoclient", "textures/cape/nenko.png");
    /** Chwila emotki pokazywana jako nieruchoma klatka (kolejnosc jak w Emotes.Emote). */
    private static final float[] FRAMES = {0.17f, 0.26f, 0.85f, 0.55f, 0.39f, 1f, 0.17f, 0.5f, 0.95f, 1.3f, 0.3f,
            0.1f, 0.25f, 2.75f, 0.3f, 4.05f};


    private EmotePreview() {
    }

    public static float still(Emotes.Emote emote) {
        return FRAMES[emote.ordinal()];
    }

    /** Rekwizyt emotki rysowanej w tej chwili (gitara, tuba) albo null. */
    private static pl.nenko.client.EmoteProps.Prop prop;

    /** Wylot tuby na ekranie i kierunek, w ktory celuje. */
    private static float muzzleX;
    private static float muzzleY;
    private static float aimX;
    private static float aimY;

    /** Skala, przy ktorej postac miesci sie w kafelku w x h (stopy 6% nad dolem). */
    public static float fit(int w, int h) {
        return Math.min(h / 2.7f, w / 2.4f);
    }

    /** Postac stoi stopami w punkcie (cx, feet); scale = piksele na blok. */
    public static void draw(GuiGraphics graphics, Emotes.Emote emote, float time, float spin,
                            float cx, float feet, float scale) {
        Emotes.Limbs limbs = new Emotes.Limbs();
        Emotes.limbs(emote, time, limbs);
        Emotes.Body b = Emotes.body(emote, time);
        // w podgladzie nizsze skoki, zeby postac mogla byc wieksza
        Emotes.Body body = new Emotes.Body(b.x(), emote == Emotes.Emote.PUSHUPS ? b.y() : b.y() * 0.35f, b.z(), b.pivot(), b.yaw(), b.roll(), b.pitch());
        // lekko z boku, zeby bylo widac glebie; pompki prawie z profilu
        float view = emote == Emotes.Emote.PUSHUPS ? 60f : emote == Emotes.Emote.ZOMBIE ? 50f : 20f;
        prop = pl.nenko.client.EmoteProps.of(emote);
        render(graphics, limbs, body, view + spin, false, cx, feet, scale);
        prop = null;
        effects(graphics, emote, time, cx, feet, scale);
    }

    /** Konfetti, serduszka i nutki w podgladzie (w grze to prawdziwe czasteczki). */
    private static void effects(GuiGraphics graphics, Emotes.Emote emote, float time, float cx, float feet, float scale) {
        if (emote == Emotes.Emote.CONFETTI && time > Emotes.CONFETTI_SHOT) {
            int[] colors = {0xFFFF5555, 0xFFFFD83D, 0xFF39E58A, 0xFF4F8CFF, 0xFF6FE7E0, 0xFFC77DFF};
            float t = time - Emotes.CONFETTI_SHOT;
            int size = Math.max(1, Math.round(scale * 0.07f));
            // blysk przy wylocie
            if (t < 0.15f) {
                int flash = Math.max(2, Math.round(scale * (0.16f + t)));
                graphics.fill(Math.round(muzzleX) - flash, Math.round(muzzleY) - flash / 2,
                        Math.round(muzzleX) + flash, Math.round(muzzleY) + flash / 2, 0xFFFFF2A8);
                graphics.fill(Math.round(muzzleX) - flash / 2, Math.round(muzzleY) - flash,
                        Math.round(muzzleX) + flash / 2, Math.round(muzzleY) + flash, 0xFFFFF2A8);
            }
            // kawalki wylatuja z wylotu wachlarzem i opadaja
            float fly = 1f - (float) Math.exp(-t * 4f);
            for (int i = 0; i < 32; i++) {
                float spread = ((i * 37) % 32 / 31f - 0.5f) * 1.3f;
                float reach = scale * (0.35f + (i * 13) % 9 * 0.08f) * fly;
                float dx = aimX * (float) Math.cos(spread) - aimY * (float) Math.sin(spread);
                float dy = aimX * (float) Math.sin(spread) + aimY * (float) Math.cos(spread);
                int px = Math.round(muzzleX + dx * reach);
                int py = Math.round(muzzleY + dy * reach + scale * 0.35f * t * t);
                graphics.fill(px, py, px + size, py + size, colors[i % colors.length]);
            }
        } else if ((emote == Emotes.Emote.HEARTS && time > 0.8f) || emote == Emotes.Emote.GUITAR) {
            boolean hearts = emote == Emotes.Emote.HEARTS;
            int size = Math.max(5, Math.round(scale * 0.36f));
            int[] notes = {0xFF39E58A, 0xFF4F8CFF, 0xFFFFD83D};
            for (int i = 0; i < 3; i++) {
                float rise = (time * 0.7f + i / 3f) % 1f;
                float side = i == 1 ? -0.75f : i == 2 ? 0.7f : 0.3f;
                pl.nenko.client.Icons.drawUi(graphics, hearts ? "fx_heart" : "fx_note",
                        Math.round(cx + side * scale) - size / 2, Math.round(feet - scale * (1.5f + rise * 0.8f)) - size / 2,
                        size, hearts ? 0xFFFF4D6D : notes[i]);
            }
        }
    }

    public static void draw(GuiGraphics graphics, Emotes.Emote emote, float time, float cx, float feet, float scale) {
        draw(graphics, emote, time, 0f, cx, feet, scale);
    }

    /** Stojaca postac z obecnym skinem. */
    public static void drawStanding(GuiGraphics graphics, float spin, float cx, float feet, float scale) {
        render(graphics, new Emotes.Limbs(), new Emotes.Body(0f, 0f, 0f, 0f, 0f, 0f, 0f), 20f + spin, false,
                cx, feet, scale);
    }

    /** Skin od tylu z peleryna. */
    public static void drawCape(GuiGraphics graphics, float cx, float feet, float scale) {
        drawCape(graphics, 0f, cx, feet, scale);
    }

    /** Jak wyzej, dodatkowo obrocone o spin stopni. */
    public static void drawCape(GuiGraphics graphics, float spin, float cx, float feet, float scale) {
        render(graphics, new Emotes.Limbs(), new Emotes.Body(0f, 0f, 0f, 0f, 0f, 0f, 0f), 200f + spin, true,
                cx, feet, scale);
    }

    /** Stojaca postac z podanym skinem, od przodu obrocona o spin stopni. */
    public static void drawSkin(GuiGraphics graphics, Identifier skin, boolean slim, float spin,
                                float cx, float feet, float scale) {
        render(graphics, skin, slim, new Emotes.Limbs(), new Emotes.Body(0f, 0f, 0f, 0f, 0f, 0f, 0f), 20f + spin,
                false, cx, feet, scale);
    }

    private static void render(GuiGraphics graphics, Emotes.Limbs limbs, Emotes.Body body, float view, boolean cape,
                               float cx, float feet, float scale) {
        Minecraft mc = Minecraft.getInstance();
        Identifier skin;
        boolean slim;
        if (pl.nenko.client.SkinLibrary.changedSkin != null) {
            skin = pl.nenko.client.SkinLibrary.changedSkin;
            slim = pl.nenko.client.SkinLibrary.changedSlim;
        } else if (mc.player != null) {
            skin = mc.player.getSkin().body().texturePath();
            slim = mc.player.getSkin().model().toString().equalsIgnoreCase("slim");
        } else {
            // w menu glownym nie ma gracza w swiecie
            var menu = SkinPreview.current();
            skin = menu.body().texturePath();
            slim = menu.model().toString().equalsIgnoreCase("slim");
        }
        render(graphics, skin, slim, limbs, body, view, cape, cx, feet, scale);
    }

    private static void render(GuiGraphics graphics, Identifier skin, boolean slim, Emotes.Limbs limbs,
                               Emotes.Body body, float view, boolean cape, float cx, float feet, float scale) {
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
        List<Face> faces = new ArrayList<>(80);
        part(faces, world, limbs.head, 0f, 0f, -4f, -8f, -4f, 8, 8, 8, 0, 0, 32, 0, 0.5f, cx, feet, scale);
        part(faces, world, new Emotes.Part(), 0f, 0f, -4f, 0f, -2f, 8, 12, 4, 16, 16, 16, 32, 0.25f, cx, feet, scale);
        if (limbs.bent) {
            float side = slim ? 0.5f : 1f;
            float half = -arm / 2f;
            bentLimb(faces, world, limbs.rightArm, limbs.rightForearm, -5f, 2f, -side, 4f, slim ? -2f : -3f, -2f, half, arm,
                    40, 16, 40, 32, cx, feet, scale);
            bentLimb(faces, world, limbs.leftArm, limbs.leftForearm, 5f, 2f, side, 4f, -1f, -2f, half, arm,
                    32, 48, 48, 48, cx, feet, scale);
            bentLimb(faces, world, limbs.rightLeg, limbs.rightShin, -1.9f, 12f, 0f, 6f, -2f, 0f, -2f, 4,
                    0, 16, 0, 32, cx, feet, scale);
            bentLimb(faces, world, limbs.leftLeg, limbs.leftShin, 1.9f, 12f, 0f, 6f, -2f, 0f, -2f, 4,
                    16, 48, 0, 48, cx, feet, scale);
        } else {
            part(faces, world, limbs.rightArm, -5f, 2f, slim ? -2f : -3f, -2f, -2f, arm, 12, 4, 40, 16, 40, 32, 0.25f, cx, feet, scale);
            part(faces, world, limbs.leftArm, 5f, 2f, -1f, -2f, -2f, arm, 12, 4, 32, 48, 48, 48, 0.25f, cx, feet, scale);
            part(faces, world, limbs.rightLeg, -1.9f, 12f, -2f, 0f, -2f, 4, 12, 4, 0, 16, 0, 32, 0.25f, cx, feet, scale);
            part(faces, world, limbs.leftLeg, 1.9f, 12f, -2f, 0f, -2f, 4, 12, 4, 16, 48, 0, 48, 0.25f, cx, feet, scale);
        }
        if (prop != null) {
            Matrix4f base = prop.onArm
                    ? new Matrix4f(world).translate(-5f, 2f, 0f).rotateZ(limbs.rightArm.z).rotateY(limbs.rightArm.y).rotateX(limbs.rightArm.x)
                    : new Matrix4f(world);
            base.translate(prop.x, prop.y, prop.z).rotateZ(prop.roll);
            if (prop.onArm) {
                Vector3f tip = base.transformPosition(new Vector3f(0f, pl.nenko.client.EmoteProps.MUZZLE, 0f));
                Vector3f ahead = base.transformPosition(new Vector3f(0f, pl.nenko.client.EmoteProps.MUZZLE + 16f, 0f));
                muzzleX = cx - tip.x * scale;
                muzzleY = feet - tip.y * scale;
                aimX = -(ahead.x - tip.x);
                aimY = -(ahead.y - tip.y);
            }
            for (pl.nenko.client.EmoteProps.Box box : prop.boxes) {
                List<Face> own = new ArrayList<>(6);
                box(own, base, box.x(), box.y(), box.z(), box.w(), box.h(), box.d(), 0f, box.u(), box.v(), cx, feet, scale);
                for (Face f : own) {
                    faces.add(new Face(f.m00(), f.m01(), f.m10(), f.m11(), f.tx(), f.ty(), f.u(), f.v(), f.w(), f.h(), f.depth(), true));
                }
            }
        }
        // od najdalszej do najblizszej
        faces.sort(Comparator.comparingDouble((Face f) -> -f.depth()));
        if (!cape) {
            blit(graphics, skin, faces, 1, 64, 64);
            return;
        }
        // peleryna: cienka plyta za plecami, lekko odchylona. Cala postac jest po jednej jej stronie,
        // wiec rysujemy ja w calosci po postaci (widok od tylu) albo przed nia (od przodu).
        Matrix4f m = new Matrix4f(world).translate(0f, 0f, 2.3f).rotateX(rad(7f));
        List<Face> outer = new ArrayList<>(1);
        face(outer, m, 5f, 0f, 1f, -5f, 0f, 1f, 5f, 16f, 1f, 1, 1, 10, 16, cx, feet, scale);
        List<Face> rest = new ArrayList<>(3);
        face(rest, m, -5f, 0f, 0f, 5f, 0f, 0f, -5f, 16f, 0f, 12, 1, 10, 16, cx, feet, scale);
        face(rest, m, -5f, 0f, 1f, -5f, 0f, 0f, -5f, 16f, 1f, 0, 1, 1, 16, cx, feet, scale);
        face(rest, m, 5f, 0f, 0f, 5f, 0f, 1f, 5f, 16f, 0f, 11, 1, 1, 16, cx, feet, scale);
        boolean fromBehind = !outer.isEmpty();
        if (fromBehind) {
            blit(graphics, skin, faces, 1, 64, 64);
        }
        blit(graphics, CAPE, rest, 16, 1024, 512);
        blit(graphics, CAPE, outer, 16, 1024, 512);
        if (!fromBehind) {
            blit(graphics, skin, faces, 1, 64, 64);
        }
    }

    /** texel = ile pikseli tekstury przypada na jeden teksel modelu. */
    private static void blit(GuiGraphics graphics, Identifier texture, List<Face> faces, int texel, int tw, int th) {
        for (Face f : faces) {
            graphics.pose().pushMatrix();
            graphics.pose().mul(new org.joml.Matrix3x2f(f.m00(), f.m01(), f.m10(), f.m11(), f.tx(), f.ty()));
            graphics.blit(RenderPipelines.GUI_TEXTURED, f.prop() ? pl.nenko.client.EmoteProps.TEXTURE : texture, 0, 0, (float) (f.u() * texel), (float) (f.v() * texel), f.w(), f.h(), f.w() * texel, f.h() * texel, tw, th);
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
            box(out, m, x, y, z, w, h, d, layer == 0 ? 0f : grow, layer == 0 ? u : ou, layer == 0 ? v : ov, cx, feet, scale);
        }
    }

    /** Konczyna z lokciem albo kolanem: dwie polowki po 6 pikseli, obie z druga warstwa. */
    private static void bentLimb(List<Face> out, Matrix4f world, Emotes.Part upper, Emotes.Part lower, float px, float py,
                                 float jointX, float jointY, float x, float y, float lowX, int w, int u, int v,
                                 int ou, int ov, float cx, float feet, float scale) {
        Matrix4f top = new Matrix4f(world).translate(px, py, 0f).rotateZ(upper.z).rotateY(upper.y).rotateX(upper.x);
        Matrix4f bottom = new Matrix4f(top).translate(jointX, jointY, 0f).rotateZ(lower.z).rotateY(lower.y).rotateX(lower.x);
        // spod: gorna polowka bierze kawalek boku, dolna prawdziwa dlon albo podeszwe
        box(out, top, x, y, -2f, w, 6, 4, 0f, u, v, u + 4 + w, v + 6, cx, feet, scale);
        box(out, top, x, y, -2f, w, 6, 4, 0.25f, ou, ov, ou + 4 + w, ov + 6, cx, feet, scale);
        box(out, bottom, lowX, 0f, -2f, w, 6, 4, 0f, u, v + 6, u + 4 + w, v, cx, feet, scale);
        box(out, bottom, lowX, 0f, -2f, w, 6, 4, 0.25f, ou, ov + 6, ou + 4 + w, ov, cx, feet, scale);
    }

    /** Szesc scian pudelka z rozwinieciem tekstury jak w modelu gracza. */
    private static void box(List<Face> out, Matrix4f m, float x, float y, float z, int w, int h, int d, float g,
                            int tu, int tv, float cx, float feet, float scale) {
        box(out, m, x, y, z, w, h, d, g, tu, tv, tu + d + w, tv, cx, feet, scale);
    }

    /** Jak wyzej, z podanym miejscem tekstury spodu. */
    private static void box(List<Face> out, Matrix4f m, float x, float y, float z, int w, int h, int d, float g,
                            int tu, int tv, int bottomU, int bottomV, float cx, float feet, float scale) {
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
        face(out, m, x0, y1, z0, x1, y1, z0, x0, y1, z1, bottomU, bottomV, w, d, cx, feet, scale);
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
        out.add(new Face(ux, uy, vx, vy, cx - o.x * scale, feet - o.y * scale, u, v, w, h, (a.z + b.z) / 2f, false));
    }
}
