package pl.nenko.client.mixin;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import pl.nenko.client.module.impl.ChatModule;

/** Dluzsza historia czatu (limit 100 w vanilli) i glowy graczy przed wiadomosciami. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {

    @ModifyConstant(method = {"addMessageToQueue", "addMessageToDisplayQueue"},
            constant = @Constant(intValue = 100), require = 0)
    private int nenko$historyLimit(int vanilla) {
        return ChatModule.historyLimit(vanilla);
    }

    @ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;"
            + "Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
            at = @At("HEAD"), argsOnly = true, require = 0)
    private Component nenko$head(Component message) {
        return ChatModule.withHead(message);
    }
}
