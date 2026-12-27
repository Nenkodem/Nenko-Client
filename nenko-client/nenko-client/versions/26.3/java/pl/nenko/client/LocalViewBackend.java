package pl.nenko.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import pl.nenko.client.mixin.LocalViewInvokerMixin;
import pl.nenko.client.mixin.MinecraftTargetMixin;
import com.mojang.renderpearl.api.GpuFormat;
import org.joml.Vector4f;

/** Drugi render swiata: Minecraft 26.3 - 26.4. */
final class LocalViewBackend {
    private static TextureTarget target;

    static void ensure(Minecraft mc, int w, int h) {
        if (target != null && target.width == w && target.height == h) {
            return;
        }
        TextureTarget old = target;
        target = new TextureTarget("nenko_local_view", w, h, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        if (old != null) {
            old.destroyBuffers();
        }
    }

    static void release(Minecraft mc) {
        if (target != null) {
            target.destroyBuffers();
            target = null;
        }
    }

    static void render(Minecraft mc) {
        RenderTarget prevTarget = mc.gameRenderer.mainRenderTarget();
        DeltaTracker dt = mc.getDeltaTracker();
        Camera camera = mc.gameRenderer.mainCamera();
        try {
            ((MinecraftTargetMixin) (Object) mc.gameRenderer).nenko$setMainTarget(target);
            camera.update(dt);
            float partial = dt.getGameTimeDeltaPartialTick(false);
            ((LocalViewInvokerMixin) mc.gameRenderer).nenko$extractCamera(dt, partial);
            mc.levelExtractor.extract(dt, camera, partial);
            LocalViewGlobals.second(target.width, target.height, camera.position());
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), new Vector4f(0f, 0f, 0f, 1f), target.getDepthTexture(), 0.0);
            mc.gameRenderer.renderLevel();
        } finally {
            ((MinecraftTargetMixin) (Object) mc.gameRenderer).nenko$setMainTarget(prevTarget);
        }
    }

    static void restore(Minecraft mc) {
        // zwykla kamera z powrotem na nas (m.in. dzwiek liczy sie z jej pozycji)
        Camera camera = mc.gameRenderer.mainCamera();
        camera.update(mc.getDeltaTracker());
        LocalViewGlobals.restore(camera.position());
    }

    static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (target != null) {
            g.blit(target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                    x, y, x + w, y + h, 0f, 1f, 1f, 0f);
        }
    }
}
