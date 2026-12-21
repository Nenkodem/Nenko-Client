package pl.nenko.client.mixin;

import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Dostep do wybranego slotu hotbara (Replay zapisuje go i odtwarza, bo serwer go nie wysyla). */
@Mixin(Inventory.class)
public interface InventoryAccessor {
    @Accessor("selected")
    int nenko$getSelected();

    @Accessor("selected")
    void nenko$setSelected(int slot);
}
