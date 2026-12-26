package pl.nenko.client.neo.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.neo.ForgeWorld;

@Mixin(LevelRenderer.class)
public class ForgeWorldMixin {
    @Inject(method = "submitBlockEntities", at = @At("RETURN"))
    private void nenko$renderWorld(PoseStack pose, LevelRenderState state, SubmitNodeStorage collector, CallbackInfo ci) {
        ForgeWorld.render(pose, state);
    }
}
