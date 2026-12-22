package pl.nenko.client.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Postep niszczenia bloku przez lokalnego gracza (serwer nie odsyla go jemu samemu) - Replay go zapisuje. */
@Mixin(MultiPlayerGameMode.class)
public interface GameModeAccessor {
    @Accessor("destroyBlockPos")
    BlockPos nenko$destroyPos();

    @Accessor("destroyProgress")
    float nenko$destroyProgress();

    @Accessor("isDestroying")
    boolean nenko$isDestroying();
}
