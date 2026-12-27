package pl.nenko.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import pl.nenko.client.mixin.MinecraftTargetMixin;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.resources.Identifier;

/** Drugi render swiata: Minecraft 1.21.11. */
final class LocalViewBackend {
    private static final Identifier ID = Identifier.fromNamespaceAndPath(NenkoClient.MOD_ID, "call/local");
    private static TextureTarget target;

    /** Tekstura nakladka na kolorowy bufor naszego celu renderowania (bez wlasnego zwalniania). */
    private static final class TargetTexture extends AbstractTexture {
        TargetTexture(RenderTarget t) {
            this.texture = t.getColorTexture();
            this.textureView = t.getColorTextureView();
            this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
        }

        @Override
        public void close() {
            // cel renderowania zamykamy sami
        }
    }

    static void ensure(Minecraft mc, int w, int h) {
        if (target != null && target.width == w && target.height == h) {
            return;
        }
        TextureTarget old = target;
        target = new TextureTarget("nenko_local_view", w, h, true);
        mc.getTextureManager().register(ID, new TargetTexture(target));
        if (old != null) {
            old.destroyBuffers();
        }
    }

    static void release(Minecraft mc) {
        if (target != null) {
            mc.getTextureManager().release(ID);
            target.destroyBuffers();
            target = null;
        }
    }

    static void render(Minecraft mc) {
        RenderTarget prevTarget = mc.getMainRenderTarget();
        HitResult prevHit = mc.hitResult;
        Entity prevPick = mc.crosshairPickEntity;
        try {
            ((MinecraftTargetMixin) (Object) mc).nenko$setMainTarget(target);
            DeltaTracker dt = mc.getDeltaTracker();
            mc.gameRenderer.updateCamera(dt);
            LocalViewGlobals.second(target.width, target.height, mc.gameRenderer.getMainCamera());
            mc.gameRenderer.renderLevel(dt);
        } finally {
            ((MinecraftTargetMixin) (Object) mc).nenko$setMainTarget(prevTarget);
            mc.hitResult = prevHit;
            mc.crosshairPickEntity = prevPick;
        }
    }

    static void restore(Minecraft mc) {
        mc.gameRenderer.updateCamera(mc.getDeltaTracker());
        LocalViewGlobals.restore(mc.gameRenderer.getMainCamera());
    }

    static void draw(GuiGraphics g, int x, int y, int w, int h) {
        g.blit(ID, x, y, x + w, y + h, 0f, 1f, 1f, 0f);
    }
}
