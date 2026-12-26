package pl.nenko.client.neo.fabric.api.client.item.v1;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import pl.nenko.client.neo.Event;

public interface ItemTooltipCallback {
    Event<ItemTooltipCallback> EVENT = new Event<>();

    void getTooltip(ItemStack stack, TooltipFlag type, List<Component> lines);
}
