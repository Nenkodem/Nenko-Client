package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.mixin.PackEntryAccessor;

import java.util.ArrayList;
import java.util.List;

/** Przeciaganie wlaczonych paczek zasobow w gore i w dol (zamiast klikania strzalek). */
public final class PackDrag {
    private static String pressed;
    private static double startY;
    private static boolean dragged;
    private static boolean prevDown;

    private PackDrag() {
    }

    public static void tick(TransferableSelectionList list) {
        if (list == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        boolean down = GLFW.glfwGetMouseButton(Compat.windowHandle(mc.getWindow()), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        if (!down) {
            pressed = null;
            dragged = false;
            prevDown = false;
            RowAnim.release();
            return;
        }
        double mx = CursorLock.x(mc) * mc.getWindow().getGuiScaledWidth() / (double) mc.getWindow().getScreenWidth();
        double my = CursorLock.y(mc) * mc.getWindow().getGuiScaledHeight() / (double) mc.getWindow().getScreenHeight();
        List<TransferableSelectionList.PackEntry> packs = new ArrayList<>();
        TransferableSelectionList.PackEntry under = null;
        for (var child : list.children()) {
            if ((Object) child instanceof TransferableSelectionList.PackEntry entry) {
                packs.add(entry);
                if (entry.isMouseOver(mx, my)) {
                    under = entry;
                }
            }
        }
        if (!prevDown) {
            pressed = null;
            dragged = false;
            // lewa czesc wiersza to ikona z przyciskami - tam nie zaczynamy przeciagania
            if (under != null && mx > list.getRowLeft() + 36) {
                pressed = under.getPackId();
                startY = my;
                RowAnim.press(pressed, my);
            }
        }
        prevDown = true;
        if (pressed == null || (!dragged && Math.abs(my - startY) < 4)) {
            return;
        }
        dragged = true;
        RowAnim.drag();
        if (under == null || under.getPackId().equals(pressed)) {
            return;
        }
        int from = -1;
        for (int i = 0; i < packs.size(); i++) {
            if (packs.get(i).getPackId().equals(pressed)) {
                from = i;
            }
        }
        if (from < 0) {
            return;
        }
        PackSelectionModel.Entry model = ((PackEntryAccessor) (Object) packs.get(from)).nenko$pack();
        if (packs.indexOf(under) < from) {
            if (model.canMoveUp()) {
                model.moveUp();
            }
        } else if (model.canMoveDown()) {
            model.moveDown();
        }
    }
}
