package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.shapes.VoxelShape;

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
}
