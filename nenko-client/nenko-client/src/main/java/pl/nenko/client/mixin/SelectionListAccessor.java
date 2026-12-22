package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Dostep do wiersza listy pod kursorem (lista serwerow - przeciaganie). */
@Mixin(AbstractSelectionList.class)
public interface SelectionListAccessor {
    @Invoker("getEntryAtPosition")
    AbstractSelectionList.Entry<?> nenko$entryAt(double x, double y);
}
