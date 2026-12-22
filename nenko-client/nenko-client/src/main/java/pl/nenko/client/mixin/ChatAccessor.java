package pl.nenko.client.mixin;

import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;

/** Dostep do pelnej historii wiadomosci czatu (od najnowszej) - uzywa go wyszukiwarka. */
@Mixin(ChatComponent.class)
public interface ChatAccessor {
    @Accessor("allMessages")
    List<GuiMessage> nenko$allMessages();

    /** Wiersze po zawinieciu, od najnowszego (to je faktycznie widac w oknie czatu). */
    @Accessor("trimmedMessages")
    List<GuiMessage.Line> nenko$trimmed();
}
