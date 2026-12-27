package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** Potrzebny tylko w 26.x (drugi widok FaceTime). */
@Mixin(Minecraft.class)
public interface LocalViewInvokerMixin {
}
