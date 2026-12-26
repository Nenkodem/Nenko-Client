package pl.nenko.client.neo.fabric.api.client.rendering.v1;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.MultiBufferSource;
import pl.nenko.client.neo.Event;

public final class WorldRenderEvents {
    public record Context(PoseStack matrixStack, MultiBufferSource consumers, Camera camera) {
    }

    public interface AfterTranslucent {
        void render(Context context);
    }

    public static final Event<AfterTranslucent> AFTER_TRANSLUCENT = new Event<>();
}
