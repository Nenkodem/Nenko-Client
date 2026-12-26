package pl.nenko.client.neo.mixin;

import java.util.List;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Forge 1.20 - 1.20.4: procesor refmap nie umie wskazac generycznej addRenderableWidget,
 * wiec dopisujemy widget bezposrednio do list ekranu (robi dokladnie to samo).
 */
@Mixin(Screen.class)
public interface ScreenInvoker {
    @Accessor("renderables")
    List<Renderable> nenko$renderables();

    @Accessor("children")
    List<GuiEventListener> nenko$children();

    @Accessor("narratables")
    List<NarratableEntry> nenko$narratables();
}
