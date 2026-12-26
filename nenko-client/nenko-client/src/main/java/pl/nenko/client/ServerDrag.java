package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import org.lwjgl.glfw.GLFW;

/** Przeciaganie serwerow na liscie multiplayer: wciskasz serwer lewym przyciskiem i przesuwasz w gore lub w dol. */
public final class ServerDrag {
    private static ServerData pressed;
    private static double startY;
    private static boolean dragged;
    private static boolean prevDown;

    private ServerDrag() {
    }

    private static Object entryAt(ServerSelectionList list, double mx, double my) {
        for (var child : list.children()) {
            if (child.isMouseOver(mx, my)) {
                return child;
            }
        }
        return null;
    }

    public static void tick(JoinMultiplayerScreen screen, ServerSelectionList list) {
        if (list == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean down = GLFW.glfwGetMouseButton(Compat.windowHandle(mc.getWindow()), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!down) {
            if (dragged) {
                screen.getServers().save();
            }
            pressed = null;
            dragged = false;
            prevDown = false;
            RowAnim.release();
            return;
        }
        double mx = CursorLock.x(mc) * mc.getWindow().getGuiScaledWidth() / (double) mc.getWindow().getScreenWidth();
        double my = CursorLock.y(mc) * mc.getWindow().getGuiScaledHeight() / (double) mc.getWindow().getScreenHeight();
        if (!prevDown) {
            pressed = null;
            dragged = false;
            // lewa czesc wiersza to ikona z przyciskami wejscia i strzalkami - tam nie zaczynamy przeciagania
            if (entryAt(list, mx, my) instanceof ServerSelectionList.OnlineServerEntry entry
                    && mx > list.getRowLeft() + 36) {
                pressed = entry.getServerData();
                startY = my;
                RowAnim.press(pressed, my);
            }
        }
        prevDown = true;
        if (pressed == null) {
            return;
        }
        if (!dragged && Math.abs(my - startY) < 4) {
            return;
        }
        dragged = true;
        RowAnim.drag();
        if (!(entryAt(list, mx, my) instanceof ServerSelectionList.OnlineServerEntry under)) {
            return;
        }
        ServerData target = under.getServerData();
        if (target == pressed) {
            return;
        }
        ServerList servers = screen.getServers();
        int from = -1;
        int to = -1;
        for (int i = 0; i < servers.size(); i++) {
            ServerData data = servers.get(i);
            if (data == pressed) {
                from = i;
            } else if (data == target) {
                to = i;
            }
        }
        if (from < 0 || to < 0) {
            return;
        }
        servers.swap(from, from + (to > from ? 1 : -1));
        list.updateOnlineServers(servers);
        for (var child : list.children()) {
            if (child instanceof ServerSelectionList.OnlineServerEntry entry && entry.getServerData() == pressed) {
                list.setSelected(entry);
                break;
            }
        }
    }
}
