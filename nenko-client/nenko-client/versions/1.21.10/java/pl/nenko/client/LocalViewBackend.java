package pl.nenko.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import pl.nenko.client.mixin.MinecraftTargetMixin;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

/** Drugi render swiata: Minecraft 1.21.8 - 1.21.10. */
final class LocalViewBackend {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(NenkoClient.MOD_ID, "call/local");
    private static TextureTarget target;

    /** Tekstura nakladka na kolorowy bufor naszego celu renderowania (bez wlasnego zwalniania). */
    private static final class TargetTexture extends AbstractTexture {
        TargetTexture(RenderTarget t) {
            this.texture = t.getColorTexture();
            this.textureView = t.getColorTextureView();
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
            mc.gameRenderer.renderLevel(mc.getDeltaTracker());
        } finally {
            ((MinecraftTargetMixin) (Object) mc).nenko$setMainTarget(prevTarget);
            mc.hitResult = prevHit;
            mc.crosshairPickEntity = prevPick;
        }
    }

    static void restore(Minecraft mc) {
        // zwykla kamera z powrotem na nas (m.in. dzwiek liczy sie z jej pozycji)
        CameraType type = mc.options.getCameraType();
        mc.gameRenderer.getMainCamera().setup(mc.level, mc.getCameraEntity() == null ? mc.player : mc.getCameraEntity(),
                !type.isFirstPerson(), type.isMirrored(), mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    static void draw(GuiGraphics g, int x, int y, int w, int h) {
        g.blit(RenderPipelines.GUI_TEXTURED, ID, x, y, 0f, 1f, w, h, 1, -1, 1, 1);
    }
}
