package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.Button;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Dostep do akcji przycisku (zeby wlasne menu pauzy mogly wywolac akcje oryginalnych przyciskow). */
@Mixin(Button.class)
public interface ButtonAccessor {
    @Accessor("onPress")
    Button.OnPress nenko$onPress();
}
