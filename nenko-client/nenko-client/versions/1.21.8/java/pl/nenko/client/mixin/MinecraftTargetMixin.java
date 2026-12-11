package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** Pusty (tryb "ten sam serwer" tylko w 1.21.11). */
@Mixin(Minecraft.class)
public interface MinecraftTargetMixin {
}
