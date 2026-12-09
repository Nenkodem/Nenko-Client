package pl.nenko.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.nio.file.Path;

/** Warstwa zgodnosci dla Minecrafta 1.21.9 / 1.21.10. */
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
        // w tej wersji grubosc linii nie jest parametrem
        ShapeRenderer.renderShape(poseStack, lines, shape, x, y, z, color);
    }

    public static void openFolder(Path dir) {
        net.minecraft.Util.getPlatform().openPath(dir);
    }
}
