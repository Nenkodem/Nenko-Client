package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** W tej wersji ustawienia shaderow nie zaleza od kamery. */
@Mixin(Minecraft.class)
public interface GlobalsMixin {
}
