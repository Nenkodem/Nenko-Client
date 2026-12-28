package pl.nenko.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;

/**
 * Zamiennik org.lwjgl.glfw.GLFW dla Minecrafta 26.3+, ktory uzywa SDL (kody klawiszy to scancody SDL).
 * Nazwy stalych i metod jak w GLFW, zeby reszta kodu byla wspolna. Przyciski myszy podawane w numeracji GLFW (0 = lewy).
 */
public final class GLFW {
    private GLFW() {
    }

    public static final int GLFW_PRESS = 1;
    public static final int GLFW_RELEASE = 0;
    public static final int GLFW_TRUE = 1;
    public static final int GLFW_FALSE = 0;
    public static final int GLFW_ICONIFIED = 0x20002;

    public static final int GLFW_KEY_UNKNOWN = 0; // SDL_SCANCODE_UNKNOWN (-1 wywala isKeyDown: IndexOutOfBounds)
    public static final int GLFW_KEY_0 = InputConstants.KEY_0;
    public static final int GLFW_KEY_9 = InputConstants.KEY_9;
    public static final int GLFW_KEY_KP_0 = 98;
    public static final int GLFW_KEY_KP_9 = 97;
    public static final int GLFW_KEY_KP_ENTER = 88;
    public static final int GLFW_KEY_B = InputConstants.KEY_B;
    public static final int GLFW_KEY_C = InputConstants.KEY_C;
    public static final int GLFW_KEY_H = InputConstants.KEY_H;
    public static final int GLFW_KEY_J = InputConstants.KEY_J;
    public static final int GLFW_KEY_R = InputConstants.KEY_R;
    public static final int GLFW_KEY_V = InputConstants.KEY_V;
    public static final int GLFW_KEY_Z = InputConstants.KEY_Z;
    public static final int GLFW_KEY_BACKSPACE = InputConstants.KEY_BACKSPACE;
    public static final int GLFW_KEY_CAPS_LOCK = InputConstants.KEY_CAPSLOCK;
    public static final int GLFW_KEY_DELETE = InputConstants.KEY_DELETE;
    public static final int GLFW_KEY_ENTER = InputConstants.KEY_RETURN;
    public static final int GLFW_KEY_ESCAPE = InputConstants.KEY_ESCAPE;
    public static final int GLFW_KEY_LEFT_ALT = InputConstants.KEY_LALT;
    public static final int GLFW_KEY_LEFT_CONTROL = InputConstants.KEY_LCONTROL;
    public static final int GLFW_KEY_LEFT_SHIFT = InputConstants.KEY_LSHIFT;
    public static final int GLFW_KEY_RIGHT_CONTROL = InputConstants.KEY_RCONTROL;
    public static final int GLFW_KEY_RIGHT_SHIFT = InputConstants.KEY_RSHIFT;

    public static final int GLFW_MOUSE_BUTTON_LEFT = 0;
    public static final int GLFW_MOUSE_BUTTON_RIGHT = 1;
    public static final int GLFW_MOUSE_BUTTON_MIDDLE = 2;

    public static int glfwGetKey(long window, int key) {
        return key > 0 && InputConstants.isKeyDown(key) ? GLFW_PRESS : GLFW_RELEASE;
    }

    public static int glfwGetMouseButton(long window, int button) {
        int mask;
        try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            mask = org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(stack.mallocFloat(1), stack.mallocFloat(1));
        }
        return button >= 0 && button < 31 && (mask & (1 << button)) != 0 ? GLFW_PRESS : GLFW_RELEASE;
    }

    public static double mouseX() {
        try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            java.nio.FloatBuffer x = stack.mallocFloat(1);
            org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(x, stack.mallocFloat(1));
            return x.get(0);
        }
    }

    public static double mouseY() {
        try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
            java.nio.FloatBuffer y = stack.mallocFloat(1);
            org.lwjgl.sdl.SDLMouse.SDL_GetMouseState(stack.mallocFloat(1), y);
            return y.get(0);
        }
    }

    public static int glfwGetWindowAttrib(long window, int attrib) {
        if (attrib == GLFW_ICONIFIED) {
            return Minecraft.getInstance().getWindow().isIconified() ? GLFW_TRUE : GLFW_FALSE;
        }
        return GLFW_FALSE;
    }

    /** Cyfra z kodu klawisza (gorny rzad albo klawiatura numeryczna) lub -1. */
    public static int digit(int code) {
        if (code >= InputConstants.KEY_1 && code <= InputConstants.KEY_9) {
            return code - InputConstants.KEY_1 + 1;
        }
        if (code == InputConstants.KEY_0) {
            return 0;
        }
        if (code >= 89 && code <= 97) {
            return code - 89 + 1;
        }
        if (code == 98) {
            return 0;
        }
        return -1;
    }
}
