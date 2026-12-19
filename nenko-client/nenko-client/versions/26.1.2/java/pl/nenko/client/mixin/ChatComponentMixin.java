package pl.nenko.client.mixin;

import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MessageSignature;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.nenko.client.module.impl.ChatModule;

/**
 * Czat: dluzsza historia (limit 100 w vanilli), stackowanie powtarzajacych sie wiadomosci ([x2], [x3]...)
 * i glowy graczy przed wiadomosciami.
 */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    /** Zapobiega petli: nasze ponowne dodanie przerobionej wiadomosci nie jest przerabiane drugi raz. */
    @Unique
    private boolean nenko$busy;

    @Shadow
    protected abstract void addMessage(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag);

    @ModifyConstant(method = {"addMessageToQueue", "addMessageToDisplayQueue"},
            constant = @Constant(intValue = 100), require = 0)
    private int nenko$historyLimit(int vanilla) {
        return ChatModule.historyLimit(vanilla);
    }

    @Inject(method = "addMessage(Lnet/minecraft/network/chat/Component;"
            + "Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/multiplayer/chat/GuiMessageSource;"
            + "Lnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$process(Component message, MessageSignature signature, GuiMessageSource source, GuiMessageTag tag, CallbackInfo ci) {
        if (nenko$busy) {
            return;
        }
        ChatComponent self = (ChatComponent) (Object) this;
        Component result = message;

        if (ChatModule.stackEnabled()) {
            boolean hasMessages = !((ChatAccessor) self).nenko$allMessages().isEmpty();
            int count = ChatModule.registerMessage(message.getString(), hasMessages);
            if (count > 1) {
                // usuwamy poprzednia kopie (najnowsza wiadomosc) i dodajemy te sama z licznikiem
                ((ChatAccessor) self).nenko$allMessages().remove(0);
                self.rescaleChat();
                result = Component.empty().append(message)
                        .append(Component.literal(" [x" + count + "]").withStyle(Style.EMPTY.withColor(0xAAAAAA)));
            }
        }
        result = ChatModule.withHead(result);

        if (result != message) {
            nenko$busy = true;
            try {
                this.addMessage(result, signature, source, tag);
            } finally {
                nenko$busy = false;
            }
            ci.cancel();
        }
    }
}
