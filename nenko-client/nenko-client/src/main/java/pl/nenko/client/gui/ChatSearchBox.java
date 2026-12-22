package pl.nenko.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Pole wyszukiwania na czacie: Enter przechodzi do kolejnej znalezionej wiadomosci (zamiast wysylac czat). */
public class ChatSearchBox extends EditBox {
    private final Runnable onEnter;

    public ChatSearchBox(Font font, int x, int y, int width, int height, Component title, Runnable onEnter) {
        super(font, x, y, width, height, title);
        this.onEnter = onEnter;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.isFocused() && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
            onEnter.run();
            return true;
        }
        return super.keyPressed(event);
    }
}
