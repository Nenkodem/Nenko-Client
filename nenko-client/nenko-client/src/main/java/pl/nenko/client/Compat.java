package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Path;

/**
 * Warstwa zgodnosci: wszystko, co ma inne API w roznych wersjach Minecrafta, jest tutaj.
 * Dla starszych wersji ten plik jest zastepowany przez versions/&lt;wersja&gt;/java/pl/nenko/client/Compat.java.
 * Ta wersja: Minecraft 1.21.11.
 */
public final class Compat {
    private Compat() {
    }

    public static VertexConsumer lines(MultiBufferSource consumers) {
        return consumers.getBuffer(RenderTypes.lines());
    }

    public static void endLines(MultiBufferSource.BufferSource source) {
        source.endBatch(RenderTypes.lines());
    }

    public static void renderShape(PoseStack poseStack, VertexConsumer lines, VoxelShape shape,
                                   double x, double y, double z, int color, float width) {
        ShapeRenderer.renderShape(poseStack, lines, shape, x, y, z, color, width);
    }

    public static void openFolder(Path dir) {
        net.minecraft.util.Util.getPlatform().openPath(dir);
    }

    /** Callback rysowania obiektow swiata (podswietlanie blokow). */
    public interface WorldBlocks {
        void render(PoseStack poseStack, MultiBufferSource consumers, Vec3 cameraPos);
    }

    public static void registerWorldRender(WorldBlocks r) {
        WorldRenderEvents.BEFORE_TRANSLUCENT.register(context ->
                r.render(context.matrices(), context.consumers(), context.worldState().cameraRenderState.pos));
    }

    /** Styl z czcionka nenkoclient:icons. */
    public static Style iconStyle() {
        return Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("nenkoclient", "icons")))
                .withColor(0xFFFFFF);
    }

    /** {nazwa, uuid bez myslnikow} albo null gdy nie znaleziono. */
    public static String[] lookupProfile(Minecraft mc, String name) {
        java.util.Optional<com.mojang.authlib.yggdrasil.response.NameAndId> found =
                mc.services().profileRepository().findProfileByName(name);
        if (found.isEmpty()) return null;
        return new String[]{found.get().name(), found.get().id().toString().replace("-", "")};
    }

    public static String playerUuid(PlayerInfo info) {
        return info.getProfile().id().toString().replace("-", "");
    }
}
