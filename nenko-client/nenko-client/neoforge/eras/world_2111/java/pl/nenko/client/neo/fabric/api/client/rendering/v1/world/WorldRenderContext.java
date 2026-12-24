package pl.nenko.client.neo.fabric.api.client.rendering.v1.world;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.state.LevelRenderState;

public record WorldRenderContext(PoseStack matrices, MultiBufferSource consumers, LevelRenderState worldState) {
}
