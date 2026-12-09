package pl.nenko.client.mixin;

import net.minecraft.client.OptionInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Pozwala wpisac wartosc opcji z pominieciem walidacji zakresu (Fullbright uzywa gamma = 15). */
@Mixin(OptionInstance.class)
public interface OptionInstanceAccessor {
    @Accessor("value")
    void nenko$setValue(Object value);
}
