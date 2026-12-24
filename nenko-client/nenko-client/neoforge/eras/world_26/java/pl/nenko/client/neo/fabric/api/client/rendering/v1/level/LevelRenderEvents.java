package pl.nenko.client.neo.fabric.api.client.rendering.v1.level;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import pl.nenko.client.neo.Event;

public final class LevelRenderEvents {
    public record Context(PoseStack poseStack, MultiBufferSource.BufferSource bufferSource) {
    }

    public interface Render {
        void render(Context context);
    }

    public static final Event<Render> AFTER_TRANSLUCENT_FEATURES = new Event<>();
}
