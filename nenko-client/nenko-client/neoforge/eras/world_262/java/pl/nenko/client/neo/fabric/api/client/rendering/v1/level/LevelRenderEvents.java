package pl.nenko.client.neo.fabric.api.client.rendering.v1.level;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import pl.nenko.client.neo.Event;

public final class LevelRenderEvents {
    public record Context(PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
    }

    public interface Render {
        void render(Context context);
    }

    public static final Event<Render> COLLECT_SUBMITS = new Event<>();
}
