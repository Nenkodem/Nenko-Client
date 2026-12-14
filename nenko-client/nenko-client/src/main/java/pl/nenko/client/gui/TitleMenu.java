package pl.nenko.client.gui;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.ClientSettings;
import pl.nenko.client.Compat;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoConfig;

/** Zwykle menu Minecrafta zostaje nietkniete; dokladamy tylko maly przycisk przelaczajacy na menu Nenko. */
public final class TitleMenu {
    /** Przycisk Replay dodawany przez TitleScreenMixin (nieuzywane do chowania, zostaje dla zgodnosci). */
    public static AbstractWidget replayButton;

    private static boolean mousePrev;

    private TitleMenu() {
    }

    public static void attach(Screen screen) {
        ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> render(g, mx, my));
    }

    private static void render(GuiGraphics g, int mx, int my) {
        Minecraft mc = Minecraft.getInstance();
        boolean down = GLFW.glfwGetMouseButton(Compat.windowHandle(mc.getWindow()), GLFW.GLFW_MOUSE_BUTTON_LEFT)
                == GLFW.GLFW_PRESS;
        boolean click = down && !mousePrev;
        mousePrev = down;
        String label = Lang.t("Nenko menu");
        int tw = mc.font.width(label) + 14;
        boolean hover = mx >= 6 && mx < 6 + tw && my >= 6 && my < 22;
        Ui.button(g, 6, 6, tw, 16, label, hover);
        if (click && hover) {
            ClientSettings.nenkoMenu = true;
            NenkoConfig.save(NenkoClient.MODULES);
            mc.setScreen(new NenkoMainMenu());
        }
    }
}
