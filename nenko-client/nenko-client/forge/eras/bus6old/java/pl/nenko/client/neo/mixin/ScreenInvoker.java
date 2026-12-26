package pl.nenko.client.neo.mixin;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Forge 1.20 - 1.20.4: procesor refmap nie radzi sobie z generyczna sygnatura, wiec podajemy ja
 * po wymazaniu typow (tak wyglada ta metoda w grze).
 */
@Mixin(Screen.class)
public interface ScreenInvoker {
    @Invoker("addRenderableWidget")
    GuiEventListener nenko$addRenderableWidget(GuiEventListener widget);
}
