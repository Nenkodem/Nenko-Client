package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** W 26.2+ cel renderowania nie jest w Minecraft (a FaceTime selfie jest tu wylaczone), wiec bez akcesora. */
@Mixin(Minecraft.class)
public interface MinecraftTargetMixin {
}
