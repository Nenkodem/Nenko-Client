package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.gui.ChatImages;
import pl.nenko.client.gui.ShotEditorScreen;
import pl.nenko.client.gui.Ui;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Okienko z miniaturka ostatniego zrzutu ekranu w prawym dolnym rogu (zamiast wpisu na czacie). */
public final class ScreenshotManager {
    private static final int W = 172;
    private static final int H = 102;
    private static final int THUMB_W = 160;
    private static final int THUMB_H = 90;

    private static Path last;
    private static long shownAt;
    private static boolean mousePrev;

    private ScreenshotManager() {
    }

    /** Wywolywane z mixina czatu: zwraca true, gdy wpis o zapisanym zrzucie ma zniknac z czatu. */
    public static boolean interceptMessage(Component message) {
        if (!ClientSettings.screenshotManager
                || !(message.getContents() instanceof TranslatableContents tc) || !tc.getKey().equals("screenshot.success")) {
            return false;
        }
        // konkretny plik z wpisu (a nie "najnowszy wg daty"), zeby miniaturka zawsze byla ostatnim zrzutem
        Path file = null;
        try {
            Object[] args = tc.getArgs();
            if (args.length > 0) {
                String name = args[0] instanceof Component c ? c.getString() : String.valueOf(args[0]);
                Path candidate = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots").resolve(name);
                if (Files.isRegularFile(candidate)) {
                    file = candidate;
                }
            }
        } catch (Exception ignored) {
            // zostaje wyszukiwanie po dacie
        }
        if (file == null) {
            List<Path> latest = ChatImages.latestScreenshots(1);
            if (latest.isEmpty()) {
                return false;
            }
            file = latest.get(0);
        }
        last = file;
        shownAt = System.currentTimeMillis();
        return true;
    }

    private static boolean visible() {
        return ClientSettings.screenshotManager && last != null
                && System.currentTimeMillis() - shownAt < 8 * 1000L;
    }

    private static void openEditor(Minecraft mc) {
        Path file = last;
        if (file != null) {
            last = null;
            mc.setScreen(new ShotEditorScreen(file));
        }
    }

    /** Rysuje okienko; mx/my &lt; 0 oznacza brak kursora (gra bez otwartego ekranu). */
    public static void render(GuiGraphics g, int mx, int my) {
        if (!visible()) {
            mousePrev = false;
            return;
        }
        int x = g.guiWidth() - W - 8;
        int y = g.guiHeight() - H - 30;
        Ui.draw9(g, Ui.PANEL, x, y, W, H);
        Ui.draw9(g, Ui.PANEL_O, x, y, W, H);
        ChatImages.Tex tex = ChatImages.thumb(last);
        if (tex != null) {
            float k = Math.min((float) THUMB_W / tex.w(), (float) THUMB_H / tex.h());
            int w = Math.round(tex.w() * k);
            int h = Math.round(tex.h() * k);
            ChatImages.draw(g, tex, x + 6 + (THUMB_W - w) / 2, y + 6 + (THUMB_H - h) / 2, w, h);
        }
        int cx = x + W - 18;
        int cy = y + 8;
        boolean overClose = mx >= cx && mx < cx + 10 && my >= cy && my < cy + 10;
        g.fill(cx - 1, cy - 1, cx + 11, cy + 11, 0xB0101014);
        Ui.text(g, "x", cx + 3, cy + 1, 1.0f, overClose ? 0xFFFF6A6A : Theme.MUTED);

        if (mx < 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean down = GLFW.glfwGetMouseButton(Compat.windowHandle(mc.getWindow()), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (down && !mousePrev) {
            if (overClose) {
                last = null;
            } else if (mx >= x && mx < x + W && my >= y && my < y + H && !(mc.screen instanceof ShotEditorScreen)) {
                openEditor(mc);
            }
        }
        mousePrev = down;
    }
}
