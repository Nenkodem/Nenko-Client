package pl.nenko.client.module.impl;

import java.nio.IntBuffer;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_Rect;
import org.lwjgl.system.MemoryStack;
import pl.nenko.client.module.Module;

/**
 * Borderless Fullscreen (SDL, Minecraft 26.3+): okno bez ramki rozciagniete na caly monitor, na ktorym stoi.
 * Wylaczenie przywraca zwykle okno w tym samym miejscu i rozmiarze. Gdy wlaczysz zwykly pelny ekran (F11),
 * ta funkcja czeka, az z niego wyjdziesz.
 */
public class BorderlessModule extends Module {
    private boolean applied;
    private int savedX;
    private int savedY;
    private int savedW;
    private int savedH;

    public BorderlessModule() {
        super("borderless", "Borderless Fullscreen", false);
    }

    private static long window() {
        return mc.getWindow().handle();
    }

    @Override
    public void onTick() {
        if (mc.options.fullscreen().get()) {
            applied = false;
            return;
        }
        if (!applied) {
            apply();
        }
    }

    @Override
    public void onDisable() {
        if (applied) {
            restore();
        }
    }

    private void apply() {
        long handle = window();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer x = stack.mallocInt(1);
            IntBuffer y = stack.mallocInt(1);
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            SDLVideo.SDL_RestoreWindow(handle);
            SDLVideo.SDL_GetWindowPosition(handle, x, y);
            SDLVideo.SDL_GetWindowSize(handle, w, h);
            savedX = x.get(0);
            savedY = y.get(0);
            savedW = w.get(0);
            savedH = h.get(0);

            int display = SDLVideo.SDL_GetDisplayForWindow(handle);
            SDL_Rect bounds = SDL_Rect.malloc(stack);
            if (display == 0 || !SDLVideo.SDL_GetDisplayBounds(display, bounds)) {
                return;
            }
            SDLVideo.SDL_SetWindowBordered(handle, false);
            SDLVideo.SDL_SetWindowPosition(handle, bounds.x(), bounds.y());
            // o 1 px wyzsze niz monitor, zeby system nie wlaczal trybu pelnoekranowego dla okna
            SDLVideo.SDL_SetWindowSize(handle, bounds.w(), bounds.h() + 1);
            applied = true;
        }
    }

    private void restore() {
        long handle = window();
        SDLVideo.SDL_SetWindowBordered(handle, true);
        SDLVideo.SDL_SetWindowSize(handle, Math.max(savedW, 1), Math.max(savedH, 1));
        SDLVideo.SDL_SetWindowPosition(handle, savedX, savedY);
        applied = false;
    }
}
