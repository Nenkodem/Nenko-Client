package pl.nenko.client.module.impl;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import pl.nenko.client.module.Module;

/**
 * Borderless Fullscreen jak w nowych wersjach gry (26.3+): pelny ekran (F11 albo opcja Fullscreen) to okno bez
 * ramki rozciagniete na caly monitor, a nie pelny ekran na wylacznosc. Alt+Tab i drugi monitor dzialaja plynnie.
 * Ponowne wlaczenie pelnego ekranu przywraca zwykle okno w tym samym miejscu i rozmiarze.
 * W 26.3+ gra ma to wbudowane, wiec tam modul sie nie pojawia.
 */
public class BorderlessModule extends Module {
    private static BorderlessModule instance;

    private boolean applied;
    private int savedX;
    private int savedY;
    private int savedW;
    private int savedH;

    public BorderlessModule() {
        super("borderless", "Borderless Fullscreen", false);
        instance = this;
    }

    /** Czy wersja gry ma juz wbudowany borderless fullscreen (26.3+, SDL3). */
    public static boolean nativeSupport() {
        try {
            com.mojang.blaze3d.platform.Window.class.getDeclaredMethod("applyFullscreenMode");
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    /** True, gdy okno jest teraz w trybie borderless (wtedy gra ma uwazac, ze jest w pelnym ekranie). */
    public static boolean applied() {
        return active() && instance.applied;
    }

    /**
     * Przelacza pelny ekran (F11 / opcja Fullscreen). Zwraca true, gdy zrobil to modul i vanillowe przelaczanie
     * ma byc pominiete; false, gdy gra jest w prawdziwym pelnym ekranie i ma z niego wyjsc sama.
     */
    public static boolean toggleFullscreen() {
        if (!active()) {
            return false;
        }
        if (instance.applied) {
            instance.restore();
            return true;
        }
        if (mc.getWindow().isFullscreen()) {
            return false;
        }
        instance.apply();
        return true;
    }

    private static long window() {
        return pl.nenko.client.Compat.windowHandle(mc.getWindow());
    }

    @Override
    public void onDisable() {
        if (applied) {
            restore();
        }
    }

    private void apply() {
        long handle = window();
        if (GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE) {
            GLFW.glfwRestoreWindow(handle);
        }
        int[] x = new int[1];
        int[] y = new int[1];
        int[] w = new int[1];
        int[] h = new int[1];
        GLFW.glfwGetWindowPos(handle, x, y);
        GLFW.glfwGetWindowSize(handle, w, h);
        savedX = x[0];
        savedY = y[0];
        savedW = w[0];
        savedH = h[0];

        // monitor, na ktorym stoi srodek okna
        long monitor = GLFW.glfwGetPrimaryMonitor();
        int centerX = savedX + savedW / 2;
        int centerY = savedY + savedH / 2;
        PointerBuffer monitors = GLFW.glfwGetMonitors();
        if (monitors != null) {
            for (int i = 0; i < monitors.limit(); i++) {
                long candidate = monitors.get(i);
                GLFWVidMode mode = GLFW.glfwGetVideoMode(candidate);
                if (mode == null) {
                    continue;
                }
                int[] mx = new int[1];
                int[] my = new int[1];
                GLFW.glfwGetMonitorPos(candidate, mx, my);
                if (centerX >= mx[0] && centerX < mx[0] + mode.width()
                        && centerY >= my[0] && centerY < my[0] + mode.height()) {
                    monitor = candidate;
                    break;
                }
            }
        }
        GLFWVidMode mode = GLFW.glfwGetVideoMode(monitor);
        if (mode == null) {
            return;
        }
        int[] mx = new int[1];
        int[] my = new int[1];
        GLFW.glfwGetMonitorPos(monitor, mx, my);

        GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
        GLFW.glfwSetWindowPos(handle, mx[0], my[0]);
        // o 1 px wyzsze niz monitor, zeby Windows nie wlaczal trybu pelnoekranowego dla okna (inaczej zrzuty ekranu
        // z systemu i nakladek pokazuja stara klatke)
        GLFW.glfwSetWindowSize(handle, mode.width(), mode.height() + 1);
        applied = true;
    }

    private void restore() {
        long handle = window();
        GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
        GLFW.glfwSetWindowSize(handle, Math.max(savedW, 1), Math.max(savedH, 1));
        GLFW.glfwSetWindowPos(handle, savedX, savedY);
        applied = false;
    }
}
