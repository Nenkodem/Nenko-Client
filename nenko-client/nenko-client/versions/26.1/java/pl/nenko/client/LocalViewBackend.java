package pl.nenko.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import pl.nenko.client.mixin.LocalViewInvokerMixin;
import pl.nenko.client.mixin.MinecraftTargetMixin;

/** Drugi render swiata: Minecraft 26.1. */
final class LocalViewBackend {
    private static TextureTarget target;

    static void ensure(Minecraft mc, int w, int h) {
        if (target != null && target.width == w && target.height == h) {
            return;
        }
        TextureTarget old = target;
        target = new TextureTarget("nenko_local_view", w, h, true);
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
        RenderTarget prevTarget = mc.getMainRenderTarget();
        DeltaTracker dt = mc.getDeltaTracker();
        Camera camera = mc.gameRenderer.getMainCamera();
        try {
            ((MinecraftTargetMixin) (Object) mc).nenko$setMainTarget(target);
            camera.update(dt);
            mc.levelRenderer.update(camera);
            float partial = dt.getGameTimeDeltaPartialTick(false);
            ((LocalViewInvokerMixin) mc.gameRenderer).nenko$extractCamera(dt, partial, camera.getCameraEntityPartialTicks(dt));
            mc.levelRenderer.extractLevel(dt, camera, camera.getCameraEntityPartialTicks(dt));
            LocalViewGlobals.second(target.width, target.height, camera.position());
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), 0xFF000000, target.getDepthTexture(), 1.0);
            mc.gameRenderer.renderLevel(dt);
        } finally {
            ((MinecraftTargetMixin) (Object) mc).nenko$setMainTarget(prevTarget);
        }
    }

    static void restore(Minecraft mc) {
        // zwykla kamera z powrotem na nas (m.in. dzwiek liczy sie z jej pozycji)
        Camera camera = mc.gameRenderer.getMainCamera();
        camera.update(mc.getDeltaTracker());
        mc.levelRenderer.update(camera);
        LocalViewGlobals.restore(camera.position());
    }

    static void draw(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (target != null) {
            g.blit(target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                    x, y, x + w, y + h, 0f, 1f, 1f, 0f);
        }
    }
}
