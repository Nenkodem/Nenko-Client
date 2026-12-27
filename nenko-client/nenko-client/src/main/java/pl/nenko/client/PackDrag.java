package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.gui.ConfirmScreen;
import pl.nenko.client.mixin.PackEntryAccessor;

import java.util.ArrayList;
import java.util.List;

/** Przeciaganie paczek zasobow: miedzy kolumnami (wlaczanie i wylaczanie) oraz w gore i w dol (kolejnosc). */
public final class PackDrag {
    private static String pressed;
    private static double startY;
    private static boolean dragged;
    private static boolean prevDown;

    private PackDrag() {
    }

    public static void tick(Screen screen, TransferableSelectionList available, TransferableSelectionList selected) {
        if (available == null || selected == null) {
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
        TransferableSelectionList.PackEntry under = entryAt(available, mx, my);
        TransferableSelectionList list = under != null ? available : selected;
        if (under == null) {
            under = entryAt(selected, mx, my);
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
        // przeniesienie na druga strone
        TransferableSelectionList.PackEntry held = find(available, pressed);
        if (held != null) {
            if (selected.isMouseOver(mx, my)) {
                enable(screen, model(held));
            }
            return;
        }
        held = find(selected, pressed);
        if (held == null) {
            return;
        }
        if (available.isMouseOver(mx, my)) {
            if (model(held).canUnselect()) {
                model(held).unselect();
            }
            return;
        }
        if (under == null || under.getPackId().equals(pressed)) {
            return;
        }
        List<TransferableSelectionList.PackEntry> packs = entries(selected);
        if (packs.indexOf(under) < packs.indexOf(held)) {
            if (model(held).canMoveUp()) {
                model(held).moveUp();
            }
        } else if (model(held).canMoveDown()) {
            model(held).moveDown();
        }
    }

    private static void enable(Screen screen, PackSelectionModel.Entry pack) {
        if (!pack.canSelect()) {
            return;
        }
        if (pack.getCompatibility().isCompatible()) {
            pack.select();
            return;
        }
        // niezgodna paczka: to samo pytanie co przy wlaczaniu kliknieciem
        pressed = null;
        dragged = false;
        RowAnim.release();
        Minecraft.getInstance().setScreen(new ConfirmScreen(screen,
                Component.translatable("pack.incompatible.confirm.title").getString(),
                pack.getCompatibility().getConfirmation().getString(), Lang.t("Enable"), pack::select));
    }

    private static PackSelectionModel.Entry model(TransferableSelectionList.PackEntry entry) {
        return ((PackEntryAccessor) (Object) entry).nenko$pack();
    }

    private static List<TransferableSelectionList.PackEntry> entries(TransferableSelectionList list) {
        List<TransferableSelectionList.PackEntry> packs = new ArrayList<>();
        for (var child : list.children()) {
            if ((Object) child instanceof TransferableSelectionList.PackEntry entry) {
                packs.add(entry);
            }
        }
        return packs;
    }

    private static TransferableSelectionList.PackEntry entryAt(TransferableSelectionList list, double mx, double my) {
        for (TransferableSelectionList.PackEntry entry : entries(list)) {
            if (entry.isMouseOver(mx, my)) {
                return entry;
            }
        }
        return null;
    }

    private static TransferableSelectionList.PackEntry find(TransferableSelectionList list, String id) {
        for (TransferableSelectionList.PackEntry entry : entries(list)) {
            if (entry.getPackId().equals(id)) {
                return entry;
            }
        }
        return null;
    }
}
