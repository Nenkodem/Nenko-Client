package pl.nenko.client.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import pl.nenko.client.CapeManager;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.compat.PlayerSkin;
import pl.nenko.client.compat.Skins;

/** Obracany model gracza w oknie kosmetykow (1.20.1 nie ma PlayerSkinWidget, rysujemy model sami). */
public final class SkinPreview {
    private static PlayerModel<LivingEntity> wide;
    private static PlayerModel<LivingEntity> slim;
    private static PlayerSkin loaded;
    private static boolean requested;
    private static boolean failed;
    private static float yaw = -5f;

    private SkinPreview() {
    }

    public static boolean available() {
        return !failed;
    }

    public static void rotate(float d) {
        yaw += d;
    }

    /** Skin zalogowanego konta (dziala tez bez swiata). */
    static PlayerSkin current() {
        Minecraft mc = Minecraft.getInstance();
        if (!requested) {
            requested = true;
            Skins.load(mc, mc.getUser().getGameProfile(), s -> loaded = s);
        }
        return loaded != null ? loaded : Skins.byId(mc.getUser().getGameProfile().getId());
    }

    public static void draw(GuiGraphics g, int x, int y, int w, int h) {
        if (failed) {
            return;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            if (wide == null) {
                wide = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
                slim = new PlayerModel<>(mc.getEntityModels().bakeLayer(ModelLayers.PLAYER_SLIM), true);
                wide.young = false;
                slim.young = false;
            }
            if (!requested) {
                requested = true;
                Skins.load(mc, mc.getUser().getGameProfile(), s -> loaded = s);
            }
            PlayerSkin skin = loaded != null ? loaded : Skins.byId(mc.getUser().getGameProfile().getId());
            PlayerModel<LivingEntity> model = "slim".equals(skin.model()) ? slim : wide;
            float scale = Math.min(h / 2.2f, w / 1.2f);
            PoseStack pose = g.pose();
            pose.pushPose();
            pose.translate(x + w / 2f, y + (h - scale * 2f) / 2f, 100f);
            pose.scale(scale, scale, -scale);
            pose.translate(0f, 1f, 0f);
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(0f, -1f, 0f);
            pose.scale(1f, 1f, -1f);
            pose.translate(0f, 0.5f, 0f);
            g.flush();
            Lighting.setupForEntityInInventory();
            model.renderToBuffer(pose, g.bufferSource().getBuffer(model.renderType(skin.texture())),
                    15728880, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
            ResourceLocation cape = new ResourceLocation("nenkoclient", "textures/cape/nenko.png");
            if (CapeManager.ownsSelf()) {
                pose.pushPose();
                pose.translate(0f, 0f, 0.125f);
                pose.mulPose(Axis.YP.rotationDegrees(180f));
                model.renderCloak(pose, g.bufferSource().getBuffer(RenderType.entitySolid(cape)),
                        15728880, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
            g.flush();
            Lighting.setupFor3DItems();
            pose.popPose();
        } catch (Throwable t) {
            failed = true;
            NenkoClient.LOGGER.warn("Nenko: podglad skina niedostepny", t);
        }
    }
}
