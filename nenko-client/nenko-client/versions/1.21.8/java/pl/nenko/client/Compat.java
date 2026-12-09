package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.nio.file.Path;

/** Warstwa zgodnosci: Minecraft 1.21.8 (grupa B: 1.21.6 - 1.21.8). */
public final class Compat {
    private Compat() {
    }

    public static VertexConsumer lines(MultiBufferSource consumers) {
        return consumers.getBuffer(RenderType.lines());
    }

    public static void endLines(MultiBufferSource.BufferSource source) {
        source.endBatch(RenderType.lines());
    }

    public static void renderShape(PoseStack poseStack, VertexConsumer lines, VoxelShape shape,
                                   double x, double y, double z, int color, float width) {
        ShapeRenderer.renderShape(poseStack, lines, shape, x, y, z, color);
    }

    public static void openFolder(Path dir) {
        net.minecraft.Util.getPlatform().openPath(dir);
    }

    public interface WorldBlocks {
        void render(PoseStack poseStack, MultiBufferSource consumers, Vec3 cameraPos);
    }

    public static void registerWorldRender(WorldBlocks r) {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context ->
                r.render(context.matrixStack(), context.consumers(), context.camera().getPosition()));
    }

    public static Style iconStyle() {
        return Style.EMPTY.withFont(ResourceLocation.fromNamespaceAndPath("nenkoclient", "icons"))
                .withColor(0xFFFFFF);
    }

    public static String[] lookupProfile(Minecraft mc, String name) {
        java.util.Optional<com.mojang.authlib.GameProfile> found =
                mc.services().profileRepository().findProfileByName(name);
        if (found.isEmpty()) return null;
        return new String[]{found.get().getName(), found.get().getId().toString().replace("-", "")};
    }

    public static String playerUuid(PlayerInfo info) {
        return info.getProfile().getId().toString().replace("-", "");
    }
}
