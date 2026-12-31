package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.util.function.Consumer;

/** Rece i nogi z lokciami i kolanami: kazda konczyna ze skina jako dwie polowki, rysowane zamiast zwyklych. */
public final class BendRig {
    /** Polowki w kolejnosci: prawa reka, lewa reka, prawa noga, lewa noga (gora, dol). */
    private static final ModelPart[][] PARTS = new ModelPart[2][];

    private BendRig() {
    }

    public static AbstractClientPlayer player(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        Entity entity = mc.level == null ? null : mc.level.getEntity(entityId);
        return entity instanceof AbstractClientPlayer player ? player : null;
    }

    public static Identifier skin(AbstractClientPlayer p) {
        return p.getSkin().body().texturePath();
    }

    public static boolean slim(AbstractClientPlayer p) {
        return p.getSkin().model().toString().equalsIgnoreCase("slim");
    }

    public static void draw(PoseStack pose, Emotes.Limbs m, boolean slim, Consumer<ModelPart> emit) {
        ModelPart[] parts = parts(slim);
        float arm = slim ? 0.5f : 1f;
        limb(pose, -5f, 2f, -arm, 4f, m.rightArm, m.rightForearm, parts[0], parts[1], emit);
        limb(pose, 5f, 2f, arm, 4f, m.leftArm, m.leftForearm, parts[2], parts[3], emit);
        limb(pose, -1.9f, 12f, 0f, 6f, m.rightLeg, m.rightShin, parts[4], parts[5], emit);
        limb(pose, 1.9f, 12f, 0f, 6f, m.leftLeg, m.leftShin, parts[6], parts[7], emit);
    }

    private static void limb(PoseStack pose, float px, float py, float jointX, float jointY, Emotes.Part upper,
                             Emotes.Part lower, ModelPart top, ModelPart bottom, Consumer<ModelPart> emit) {
        pose.pushPose();
        pose.translate(px / 16f, py / 16f, 0f);
        rotate(pose, upper);
        emit.accept(top);
        pose.translate(jointX / 16f, jointY / 16f, 0f);
        rotate(pose, lower);
        emit.accept(bottom);
        pose.popPose();
    }

    private static void rotate(PoseStack pose, Emotes.Part p) {
        pose.mulPose(Axis.ZP.rotation(p.z));
        pose.mulPose(Axis.YP.rotation(p.y));
        pose.mulPose(Axis.XP.rotation(p.x));
    }

    private static ModelPart[] parts(boolean slim) {
        int at = slim ? 1 : 0;
        if (PARTS[at] == null) {
            int w = slim ? 3 : 4;
            float right = slim ? -2f : -3f;
            float half = -w / 2f;
            PARTS[at] = new ModelPart[] {
                    part(right, -2f, w, 40, 16, 40, 32, false), part(half, 0f, w, 40, 22, 40, 38, true),
                    part(-1f, -2f, w, 32, 48, 48, 48, false), part(half, 0f, w, 32, 54, 48, 54, true),
                    part(-2f, 0f, 4, 0, 16, 0, 32, false), part(-2f, 0f, 4, 0, 22, 0, 38, true),
                    part(-2f, 0f, 4, 16, 48, 0, 48, false), part(-2f, 0f, 4, 16, 54, 0, 54, true)};
        }
        return PARTS[at];
    }

    /**
     * Polowka (6 pikseli dlugosci) z druga warstwa skina. Spod pudelka ze skina to dlon albo podeszwa, wiec gorna
     * polowka dostaje na spodzie cienka plytke z kawalkiem boku, a dolna plytke z prawdziwym spodem.
     */
    private static ModelPart part(float x, float y, int w, int u, int v, int ou, int ov, boolean lower) {
        int shift = lower ? 0 : 6;
        int base = lower ? v - 6 : v;
        int overlay = lower ? ov - 6 : ov;
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("limb", CubeListBuilder.create()
                .texOffs(u, v).addBox(x, y, -2f, w, 6, 4)
                .texOffs(ou, ov).addBox(x, y, -2f, w, 6, 4, new CubeDeformation(0.25f))
                .texOffs(u, base + shift).addBox(x, y + 5.98f, -2f, w, 0.04f, 4)
                .texOffs(ou, overlay + shift).addBox(x, y + 6.23f, -2f, w, 0.04f, 4, new CubeDeformation(0.25f, 0f, 0.25f)),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64).bakeRoot();
    }
}
