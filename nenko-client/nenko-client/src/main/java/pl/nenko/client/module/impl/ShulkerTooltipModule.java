package pl.nenko.client.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Compat;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;

import java.util.ArrayList;
import java.util.List;

/**
 * Podglad zawartosci shulkera w ekwipunku: siatka 9x3 zamiast listy "x4 Diament...".
 * Pokazuje sie po Shiftcie (albo zawsze). Klawisz blokady "przypina" podglad, wiec mozna zjechac kursorem
 * na itemy ze shulkera i zobaczyc ich zwykle podpowiedzi (np. enchanty). Dziala w trybie przytrzymania albo przelaczania.
 */
public class ShulkerTooltipModule extends Module {
    private static final int CELL = 18;
    private static final int PAD = 4;
    private static final int TITLE_H = 12;

    private static ShulkerTooltipModule instance;

    private final BoolSetting always;
    private final BoolSetting lock;
    private final BoolSetting toggleMode;
    private final ChoiceSetting layout;

    private ItemStack lockedStack = ItemStack.EMPTY;
    private int lockX;
    private int lockY;
    private Screen lockedScreen;
    private boolean keyPrev;

    public ShulkerTooltipModule() {
        super("shulker", "Shulker Tooltip", false);
        always = addSetting(new BoolSetting("sb_always", "Show without Shift", false));
        layout = addSetting(new ChoiceSetting("sb_layout", "Item layout",
                new int[] {0, 1}, new String[] {"As in shulker", "Merged totals"}, 0));
        lock = addSetting(new BoolSetting("sb_lock", "Lock tooltip with a key", true));
        KeySetting key = addSetting(new KeySetting("sb_key", "Lock key", () -> NenkoClient.SHULKER_LOCK_KEY));
        toggleMode = addSetting(new BoolSetting("sb_toggle", "Toggle mode (instead of holding)", false));
        key.setVisibleWhen(lock::get);
        toggleMode.setVisibleWhen(lock::get);
        instance = this;
    }

    private static boolean keyDown() {
        var mapping = NenkoClient.SHULKER_LOCK_KEY;
        InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(mapping);
        if (key.getValue() == GLFW.GLFW_KEY_UNKNOWN) {
            return false;
        }
        long window = Compat.windowHandle(mc.getWindow());
        if (key.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;
        }
        return GLFW.glfwGetKey(window, key.getValue()) == GLFW.GLFW_PRESS;
    }

    private static boolean shiftDown() {
        long window = Compat.windowHandle(mc.getWindow());
        return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
    }

    private static boolean isShulker(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock
                && contents(stack) != null;
    }

    private static ItemContainerContents contents(ItemStack stack) {
        ItemContainerContents c = stack.get(DataComponents.CONTAINER);
        return c == null || c.nonEmptyStream().findAny().isEmpty() ? null : c;
    }

    private static int tint(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock box && box.getColor() != null) {
            return box.getColor().getFireworkColor();
        }
        return 0x9A6EA8;
    }

    /** Wywolywane zamiast vanillowego renderTooltip kontenera. Zwraca true, gdy podglad sam narysowal podpowiedz. */
    public static boolean render(AbstractContainerScreen<?> screen, Slot hovered, GuiGraphics g, int mx, int my) {
        ShulkerTooltipModule self = instance;
        return self != null && self.isEnabled() && self.draw(screen, hovered, g, mx, my);
    }

    private boolean draw(AbstractContainerScreen<?> screen, Slot hovered, GuiGraphics g, int mx, int my) {
        if (lockedScreen != null && lockedScreen != screen) {
            lockedStack = ItemStack.EMPTY;
            lockedScreen = null;
        }
        ItemStack hoverStack = hovered != null && hovered.hasItem() ? hovered.getItem() : ItemStack.EMPTY;
        boolean wants = isShulker(hoverStack) && (always.get() || shiftDown());
        boolean down = lock.get() && keyDown();
        boolean locked = !lockedStack.isEmpty();
        if (lock.get()) {
            if (toggleMode.get()) {
                if (down && !keyPrev) {
                    if (locked) {
                        locked = false;
                    } else if (wants) {
                        lockedStack = hoverStack;
                        locked = true;
                        place(screen, mx, my, hoverStack);
                    }
                }
            } else if (!down) {
                locked = false;
            } else if (!locked && wants) {
                lockedStack = hoverStack;
                locked = true;
                place(screen, mx, my, hoverStack);
            }
        } else {
            locked = false;
        }
        keyPrev = down;
        if (!locked) {
            lockedStack = ItemStack.EMPTY;
            lockedScreen = null;
        } else {
            lockedScreen = screen;
        }
        ItemStack stack = locked ? lockedStack : hoverStack;
        if (!locked && !wants) {
            return false;
        }

        List<ItemStack> cells = cellsOf(stack);
        int pw = 9 * CELL + PAD * 2;
        int ph = 3 * CELL + PAD * 2 + TITLE_H;
        int x;
        int y;
        if (locked) {
            x = lockX;
            y = lockY;
        } else {
            int[] p = position(screen, mx, my, pw, ph);
            x = p[0];
            y = p[1];
        }
        Font font = mc.font;
        int rgb = tint(stack);
        int border = 0xFF000000 | rgb;
        int bg = 0xF0100010;

        Compat.overlayBegin(g);
        g.fill(x - 1, y - 1, x + pw + 1, y + ph + 1, border);
        g.fill(x, y, x + pw, y + ph, bg);
        g.drawString(font, stack.getHoverName(), x + PAD, y + PAD - 1, 0xFFFFFFFF);
        int gx = x + PAD;
        int gy = y + PAD + TITLE_H;
        int hoverCell = -1;
        for (int i = 0; i < 27; i++) {
            int cx = gx + (i % 9) * CELL;
            int cy = gy + (i / 9) * CELL;
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, 0x66000000 | rgb & 0x00FFFFFF);
            if (locked && mx >= cx && mx < cx + CELL - 1 && my >= cy && my < cy + CELL - 1) {
                hoverCell = i;
            }
        }
        boolean merged = layout.get() == 1;
        for (int i = 0; i < 27 && i < cells.size(); i++) {
            ItemStack cell = cells.get(i);
            if (cell.isEmpty()) {
                continue;
            }
            int cx = gx + (i % 9) * CELL;
            int cy = gy + (i / 9) * CELL;
            g.renderItem(cell, cx + 1, cy + 1);
            g.renderItemDecorations(font, cell, cx + 1, cy + 1, merged ? count(cell) : null);
        }
        if (hoverCell >= 0) {
            int cx = gx + (hoverCell % 9) * CELL;
            int cy = gy + (hoverCell / 9) * CELL;
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, 0x80FFFFFF);
        }
        Compat.overlayEnd(g);
        if (hoverCell >= 0 && hoverCell < cells.size() && !cells.get(hoverCell).isEmpty()) {
            Compat.itemTooltip(g, font, cells.get(hoverCell), mx, my);
        }
        return true;
    }

    private static String count(ItemStack stack) {
        int n = stack.getCount();
        if (n <= 1) {
            return "";
        }
        return n >= 10000 ? (n / 1000) + "k" : String.valueOf(n);
    }

    private void place(AbstractContainerScreen<?> screen, int mx, int my, ItemStack stack) {
        int[] p = position(screen, mx, my, 9 * CELL + PAD * 2, 3 * CELL + PAD * 2 + TITLE_H);
        lockX = p[0];
        lockY = p[1];
    }

    private static int[] position(Screen screen, int mx, int my, int pw, int ph) {
        int x = mx + 12;
        int y = my - 12;
        if (x + pw > screen.width - 2) {
            x = Math.max(2, mx - 12 - pw);
        }
        if (y + ph > screen.height - 2) {
            y = screen.height - 2 - ph;
        }
        return new int[] {x, Math.max(2, y)};
    }

    /** 27 komorek: albo dokladnie jak w shulkerze, albo zsumowane takie same itemy (4x64 -> 256). */
    private List<ItemStack> cellsOf(ItemStack stack) {
        ItemContainerContents contents = contents(stack);
        List<ItemStack> raw = new ArrayList<>();
        if (contents != null) {
            contents.stream().forEach(raw::add);
        }
        if (layout.get() != 1) {
            return raw;
        }
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack item : raw) {
            if (item.isEmpty()) {
                continue;
            }
            boolean found = false;
            for (ItemStack m : merged) {
                if (ItemStack.isSameItemSameComponents(m, item)) {
                    m.grow(item.getCount());
                    found = true;
                    break;
                }
            }
            if (!found) {
                merged.add(item.copy());
            }
        }
        return merged;
    }
}
