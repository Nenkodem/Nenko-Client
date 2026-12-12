package pl.nenko.client.module.impl;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.ChatFormatting;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.HopperBlock;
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
public class ContainerTooltipModule extends Module {
    private static final int CELL = 18;
    private static final int PAD = 7;
    private static final int TITLE_H = 12;

    private static ContainerTooltipModule instance;

    private final BoolSetting always;
    private final BoolSetting lock;
    private final BoolSetting toggleMode;
    private final ChoiceSetting layout;

    private ItemStack lockedStack = ItemStack.EMPTY;
    private int lockX;
    private int lockY;
    private Screen lockedScreen;
    private boolean keyPrev;

    public ContainerTooltipModule() {
        super("containers", "Container Tooltip", false);
        always = addSetting(new BoolSetting("sb_always", "Show without Shift", false));
        layout = addSetting(new ChoiceSetting("sb_layout", "Layout",
                new int[] {0, 1}, new String[] {"Original", "Merged"}, 0));
        lock = addSetting(new BoolSetting("sb_lock", "Lock with a key", true));
        KeySetting key = addSetting(new KeySetting("sb_key", "Lock key", () -> NenkoClient.CONTAINER_LOCK_KEY));
        toggleMode = addSetting(new BoolSetting("sb_toggle", "Toggle mode", false));
        key.setVisibleWhen(lock::get);
        toggleMode.setVisibleWhen(lock::get);
        instance = this;
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> enderCache = null);
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> onTooltip(stack, lines));
    }

    /** Zamiast listy "Diament x4..." dajemy tylko podpowiedz, jak otworzyc podglad. */
    private void onTooltip(ItemStack stack, List<Component> lines) {
        if (!isEnabled() || contents(stack) == null) {
            return;
        }
        lines.removeIf(line -> line.getContents() instanceof TranslatableContents tc
                && tc.getKey().startsWith("container.shulkerBox."));
        if (!always.get()) {
            lines.add(Component.literal(Lang.t("Hold Shift to preview")).withStyle(ChatFormatting.GRAY));
        }
    }

    private static boolean keyDown() {
        var mapping = NenkoClient.CONTAINER_LOCK_KEY;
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
        return !stack.isEmpty() && contents(stack) != null;
    }

    /** {kolumny, rzedy}: shulker/skrzynia/beczka 9x3, lej 5x1, dozownik 3x3, inne - wg liczby przedmiotow. */
    private static int[] gridOf(ItemStack stack, int items) {
        if (stack.getItem() instanceof BlockItem item) {
            var block = item.getBlock();
            if (block instanceof ShulkerBoxBlock || block instanceof ChestBlock || block instanceof BarrelBlock
                    || block instanceof EnderChestBlock) {
                return new int[] {9, 3};
            }
            if (block instanceof HopperBlock) {
                return new int[] {5, 1};
            }
            if (block instanceof DispenserBlock) {
                return new int[] {3, 3};
            }
        }
        int rows = Math.max(1, Math.min(6, (items + 8) / 9));
        return new int[] {9, rows};
    }

    /** Ostatnio widziana zawartosc enderchesta (klient jej nie zna, dopoki go nie otworzysz). */
    private static List<ItemStack> enderCache;

    private static boolean isEnderChest(ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock() instanceof EnderChestBlock;
    }

    private static List<ItemStack> contents(ItemStack stack) {
        if (isEnderChest(stack)) {
            List<ItemStack> live = liveEnder();
            return live != null ? live : enderCache;
        }
        ItemContainerContents c = stack.get(DataComponents.CONTAINER);
        if (c == null || c.nonEmptyStream().findAny().isEmpty()) {
            return null;
        }
        List<ItemStack> list = new ArrayList<>();
        c.stream().forEach(list::add);
        return list;
    }

    /** W jednym graczu serwer jest u nas, wiec enderchest czytamy na zywo (na serwerach zdalnych klient go nie dostaje). */
    private static List<ItemStack> liveEnder() {
        var server = mc.getSingleplayerServer();
        if (server == null || mc.player == null) {
            return null;
        }
        var player = server.getPlayerList().getPlayer(mc.player.getUUID());
        if (player == null) {
            return null;
        }
        var inv = player.getEnderChestInventory();
        List<ItemStack> list = new ArrayList<>();
        boolean any = false;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack item = inv.getItem(i);
            any |= !item.isEmpty();
            list.add(item);
        }
        return any ? list : null;
    }

    @Override
    public void onTick() {
        if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen screen
                && screen.getMenu().getRowCount() == 3
                && screen.getTitle().getString().equals(net.minecraft.world.level.block.Blocks.ENDER_CHEST.getName().getString())) {
            List<ItemStack> list = new ArrayList<>();
            boolean any = false;
            for (int i = 0; i < 27; i++) {
                ItemStack item = screen.getMenu().getSlot(i).getItem().copy();
                any |= !item.isEmpty();
                list.add(item);
            }
            enderCache = any ? list : null;
        }
    }

    private static int tint(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock box && box.getColor() != null) {
            return box.getColor().getFireworkColor();
        }
        return -1; // inne kontenery: zwykla szarosc
    }

    /** Wywolywane zamiast vanillowego renderTooltip kontenera. Zwraca true, gdy podglad sam narysowal podpowiedz. */
    public static boolean render(AbstractContainerScreen<?> screen, Slot hovered, GuiGraphics g, int mx, int my) {
        ContainerTooltipModule self = instance;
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
        int[] grid = gridOf(stack, cells.size());
        int cols = grid[0];
        int rows = grid[1];
        int pw = cols * CELL + PAD * 2;
        int ph = rows * CELL + PAD * 2 + TITLE_H;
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

        // wyglad jak vanillowe GUI: szare tlo z fazowaniem, ciemne wglebione sloty; kolor shulkera barwi tlo
        int base = rgb < 0 ? 0xC6C6C6 : mix(0xC6C6C6, rgb, 0.55f);
        int light = 0xFF000000 | mix(base, 0xFFFFFF, 0.75f);
        int dark = 0xFF000000 | mix(base, 0x000000, 0.55f);
        int face = 0xFF000000 | base;
        int slotFace = 0xFF000000 | mix(base, 0x000000, 0.28f);
        Compat.overlayBegin(g);
        g.fill(x, y + 1, x + pw, y + ph - 1, 0xFF000000);
        g.fill(x + 1, y, x + pw - 1, y + ph, 0xFF000000);
        g.fill(x + 1, y + 1, x + pw - 1, y + ph - 1, face);
        g.fill(x + 1, y + 1, x + pw - 2, y + 2, light);
        g.fill(x + 1, y + 1, x + 2, y + ph - 2, light);
        g.fill(x + 2, y + ph - 2, x + pw - 1, y + ph - 1, dark);
        g.fill(x + pw - 2, y + 2, x + pw - 1, y + ph - 1, dark);
        g.drawString(font, stack.getHoverName(), x + PAD, y + PAD - 1, 0xFF404040, false);
        int gx = x + PAD;
        int gy = y + PAD + TITLE_H;
        int hoverCell = -1;
        int total = cols * rows;
        for (int i = 0; i < total; i++) {
            int cx = gx + (i % cols) * CELL;
            int cy = gy + (i / cols) * CELL;
            g.fill(cx, cy, cx + CELL, cy + CELL, light);
            g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, dark);
            g.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, slotFace);
            if (locked && mx >= cx && mx < cx + CELL && my >= cy && my < cy + CELL) {
                hoverCell = i;
            }
        }
        boolean merged = layout.get() == 1;
        for (int i = 0; i < total && i < cells.size(); i++) {
            ItemStack cell = cells.get(i);
            if (cell.isEmpty()) {
                continue;
            }
            int cx = gx + (i % cols) * CELL;
            int cy = gy + (i / cols) * CELL;
            g.renderItem(cell, cx + 1, cy + 1);
            g.renderItemDecorations(font, cell, cx + 1, cy + 1, merged ? count(cell) : null);
        }
        if (hoverCell >= 0) {
            int cx = gx + (hoverCell % cols) * CELL;
            int cy = gy + (hoverCell / cols) * CELL;
            g.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 0x80FFFFFF);
        }
        Compat.overlayEnd(g);
        if (hoverCell >= 0 && hoverCell < cells.size() && !cells.get(hoverCell).isEmpty()) {
            Compat.itemTooltip(g, font, cells.get(hoverCell), mx, my);
        }
        return true;
    }

    private static int mix(int a, int b, float t) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - t) + ((b >> 16) & 0xFF) * t);
        int gr = (int) (((a >> 8) & 0xFF) * (1 - t) + ((b >> 8) & 0xFF) * t);
        int bl = (int) ((a & 0xFF) * (1 - t) + (b & 0xFF) * t);
        return (r << 16) | (gr << 8) | bl;
    }

    private static String count(ItemStack stack) {
        int n = stack.getCount();
        if (n <= 1) {
            return "";
        }
        return n >= 10000 ? (n / 1000) + "k" : String.valueOf(n);
    }

    private void place(AbstractContainerScreen<?> screen, int mx, int my, ItemStack stack) {
        int[] grid = gridOf(stack, cellsOf(stack).size());
        int[] p = position(screen, mx, my, grid[0] * CELL + PAD * 2, grid[1] * CELL + PAD * 2 + TITLE_H);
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
        List<ItemStack> raw = new ArrayList<>();
        List<ItemStack> contents = contents(stack);
        if (contents != null) {
            for (ItemStack item : contents) {
                raw.add(item.copy());
            }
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
