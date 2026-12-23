package pl.nenko.client;

import org.lwjgl.PointerBuffer;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import net.minecraft.client.Minecraft;

/**
 * Borderless Fullscreen jak w nowych wersjach gry (26.3+): pelny ekran (F11 albo opcja Fullscreen) to okno bez
 * ramki rozciagniete na caly monitor, a nie pelny ekran na wylacznosc. Alt+Tab i drugi monitor dzialaja plynnie.
 * Ponowne wlaczenie pelnego ekranu przywraca zwykle okno w tym samym miejscu i rozmiarze.
 * W 26.3+ gra ma to wbudowane, wiec tam ustawienie sie nie pojawia.
 */
public final class Borderless {
    private static final Minecraft mc = Minecraft.getInstance();
    private static boolean applied;

    private static int savedX;
    private static int savedY;
    private static int savedW;
    private static int savedH;

    private Borderless() {
    }

    /** Czy wersja gry ma juz wbudowany borderless fullscreen (26.3+, SDL3). */
    public static boolean nativeSupport() {
        if (nativeCache == null) {
            boolean found;
            try {
                com.mojang.blaze3d.platform.Window.class.getDeclaredMethod("applyFullscreenMode");
                found = true;
            } catch (ReflectiveOperationException | LinkageError e) {
                found = false;
            }
            nativeCache = found;
        }
        return nativeCache;
    }

    private static Boolean nativeCache;

    public static boolean active() {
        return ClientSettings.borderless && !nativeSupport();
    }

    /** True, gdy okno jest teraz w trybie borderless (wtedy gra ma uwazac, ze jest w pelnym ekranie). */
    public static boolean applied() {
        return active() && applied;
    }

    /**
     * Przelacza pelny ekran (F11 / opcja Fullscreen). Zwraca true, gdy zrobilo to ustawienie i vanillowe przelaczanie
     * ma byc pominiete; false, gdy gra jest w prawdziwym pelnym ekranie i ma z niego wyjsc sama.
     */
    public static boolean toggleFullscreen() {
        if (!active()) {
            return false;
        }
        if (applied) {
            restore();
            return true;
        }
        if (mc.getWindow().isFullscreen()) {
            return false;
        }
        apply();
        return true;
    }

    /** Wywolywane po zmianie ustawienia: wylaczenie przywraca zwykle okno. */
    public static void settingChanged() {
        if (!ClientSettings.borderless && applied) {
            restore();
        }
    }

    private static long window() {
        return pl.nenko.client.Compat.windowHandle(mc.getWindow());
    }

    private static void apply() {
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

    private static void restore() {
        long handle = window();
        GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
        GLFW.glfwSetWindowSize(handle, Math.max(savedW, 1), Math.max(savedH, 1));
        GLFW.glfwSetWindowPos(handle, savedX, savedY);
        applied = false;
    }
}
