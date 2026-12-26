package pl.nenko.client.neo.mixin;

import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Forge 1.20 - 1.20.4: refmap nie obsluguje tej metody generycznej, wiec podajemy nazwe SRG (addRenderableWidget). */
@Mixin(Screen.class)
public interface ScreenInvoker {
    @Invoker(value = "m_142416_", remap = false)
    <T extends GuiEventListener & Renderable & NarratableEntry> T nenko$addRenderableWidget(T widget);
}
