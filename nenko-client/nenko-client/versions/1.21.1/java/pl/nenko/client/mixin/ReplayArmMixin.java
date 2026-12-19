package pl.nenko.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

/** 1.21.1: ta poprawka (reka gracza w replayu) nie jest dostepna. */
@Mixin(Minecraft.class)
public abstract class ReplayArmMixin {
}
