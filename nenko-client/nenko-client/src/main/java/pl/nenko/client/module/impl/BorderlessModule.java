package pl.nenko.client.module.impl;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import pl.nenko.client.module.Module;

/**
 * Borderless Fullscreen: okno bez ramki rozciagniete na caly monitor (zamiast pelnego ekranu na wylacznosc).
 * Dzieki temu Alt+Tab i przechodzenie na drugi monitor dzialaja plynnie. Wylaczenie przywraca zwykle okno
 * w tym samym miejscu i rozmiarze. Gdy wlaczysz zwykly pelny ekran (F11), ta funkcja czeka, az z niego wyjdziesz.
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
        return pl.nenko.client.Compat.windowHandle(mc.getWindow());
    }

    @Override
    public void onTick() {
        if (mc.getWindow().isFullscreen()) {
            // zwykly pelny ekran przejal okno - po wyjsciu z niego zastosujemy borderless od nowa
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
