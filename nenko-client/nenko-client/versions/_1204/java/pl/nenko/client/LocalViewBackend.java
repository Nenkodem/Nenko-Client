package pl.nenko.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;
import pl.nenko.client.mixin.MinecraftTargetMixin;
import java.io.IOException;
import net.minecraft.client.CameraType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.Util;
import com.mojang.blaze3d.vertex.PoseStack;

/** Drugi render swiata: Minecraft 1.20.1 - 1.20.4. */
final class LocalViewBackend {
    private static final ResourceLocation ID = ResourceLocation.tryParse(NenkoClient.MOD_ID + ":call/local");
    private static TextureTarget target;

    /** Tekstura wskazujaca na kolorowy bufor naszego celu renderowania (bez wlasnego zwalniania). */
    private static final class TargetTexture extends AbstractTexture {
        private final RenderTarget owner;

        TargetTexture(RenderTarget owner) {
            this.owner = owner;
        }

        @Override
        public int getId() {
            return owner.getColorTextureId();
        }

        @Override
        public void releaseId() {
            // cel renderowania zamykamy sami
        }

        // przed 1.21.4 metoda abstrakcyjna, pozniej zbedna (dlatego bez @Override)
        public void load(ResourceManager manager) throws IOException {
        }
    }

    static void ensure(Minecraft mc, int w, int h) {
        if (target != null && target.width == w && target.height == h) {
            return;
        }
        TextureTarget old = target;
        target = new TextureTarget(w, h, true, Minecraft.ON_OSX);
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
            target.bindWrite(true);
            mc.gameRenderer.renderLevel(mc.getFrameTime(), Util.getNanos(), new PoseStack());
        } finally {
            ((MinecraftTargetMixin) (Object) mc).nenko$setMainTarget(prevTarget);
            prevTarget.bindWrite(true);
            mc.hitResult = prevHit;
            mc.crosshairPickEntity = prevPick;
        }
    }

    static void restore(Minecraft mc) {
        // zwykla kamera z powrotem na nas (m.in. dzwiek liczy sie z jej pozycji)
        CameraType type = mc.options.getCameraType();
        mc.gameRenderer.getMainCamera().setup(mc.level, mc.getCameraEntity() == null ? mc.player : mc.getCameraEntity(),
                !type.isFirstPerson(), type.isMirrored(), mc.getFrameTime());
    }

    static void draw(GuiGraphics g, int x, int y, int w, int h) {
        g.blit(ID, x, y, w, h, 0f, 1f, 1, -1, 1, 1);
    }
}
