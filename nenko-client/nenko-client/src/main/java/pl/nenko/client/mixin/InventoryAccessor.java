package pl.nenko.client.mixin;

import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Wybrany slot hotbara (Replay trzyma przedmiot nagrywajacego zawsze w pierwszym slocie). */
@Mixin(Inventory.class)
public interface InventoryAccessor {
    @Accessor("selected")
    void nenko$setSelected(int slot);
}
