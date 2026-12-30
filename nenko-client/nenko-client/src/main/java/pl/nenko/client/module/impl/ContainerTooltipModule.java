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
    private final BoolSetting colored;
    private final BoolSetting rounded;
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
        always = addSetting(new BoolSetting("sb_always", "Always show", false));
        layout = addSetting(new ChoiceSetting("sb_layout", "Layout",
                new int[] {0, 1}, new String[] {"Original", "Merged"}, 0));
        colored = addSetting(new BoolSetting("sb_color", "Shulker colours", true));
        rounded = addSetting(new BoolSetting("sb_round", "Rounded slots", false));
        lock = addSetting(new BoolSetting("sb_lock", "Lock with a key", true));
        KeySetting key = addSetting(new KeySetting("sb_key", "Lock key", () -> NenkoClient.CONTAINER_LOCK_KEY));
        toggleMode = addSetting(new BoolSetting("sb_toggle", "Toggle mode", false));
        key.setVisibleWhen(lock::get);
        toggleMode.setVisibleWhen(lock::get);
        instance = this;
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> onTooltip(stack, lines));
    }

    /** Zamiast listy "Diament x4..." dajemy tylko podpowiedz, jak otworzyc podglad. */
    private void onTooltip(ItemStack stack, List<Component> lines) {
        if (!isEnabled()) {
            return;
        }
        List<ItemStack> items = contents(stack);
        if (items == null) {
            return;
        }
        // 1.20 - 1.20.4: linie listy to "Nazwa xN" bez klucza tlumaczenia, wiec porownujemy sam tekst
        for (ItemStack item : items) {
            if (!item.isEmpty()) {
                String listed = item.getHoverName().getString() + " x" + item.getCount();
                lines.removeIf(line -> line.getString().equals(listed));
            }
        }
        lines.removeIf(line -> line.getContents() instanceof TranslatableContents tc
                && (tc.getKey().startsWith("item.container.") || tc.getKey().startsWith("container.shulkerBox.")));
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
        return GLFW.glfwGetKey(window, key.getValue()) == GLFW.GLFW_PRESS
                && pl.nenko.client.KeyCombos.held(NenkoClient.CONTAINER_LOCK_KEY);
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

    private static List<ItemStack> contents(ItemStack stack) {
        ItemContainerContents c = stack.get(DataComponents.CONTAINER);
        if (c == null || c.nonEmptyStream().findAny().isEmpty()) {
            return null;
        }
        List<ItemStack> list = new ArrayList<>();
        c.stream().forEach(list::add);
        return list;
    }

    private static final java.util.Map<String, Integer> TINTS = new java.util.HashMap<>();

    /** Kolor shulkera = srednia z prawdziwej tekstury wieka (wiec dokladnie taki, jaki ma blok). */
    private static int tint(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item && item.getBlock() instanceof ShulkerBoxBlock box)) {
            return -1; // inne kontenery: zwykla szarosc
        }
        String name = box.getColor() == null ? "shulker" : "shulker_" + box.getColor().getName();
        Integer cached = TINTS.get(name);
        if (cached != null) {
            return cached;
        }
        int color = box.getColor() != null ? box.getColor().getFireworkColor() : 0x956A9E;
        try {
            var res = mc.getResourceManager().getResource(
                    net.minecraft.resources.Identifier.withDefaultNamespace("textures/entity/shulker/" + name + ".png"));
            if (res.isPresent()) {
                try (var in = res.get().open(); var img = com.mojang.blaze3d.platform.NativeImage.read(in)) {
                    long r = 0;
                    long g = 0;
                    long b = 0;
                    int n = 0;
                    for (int y = 0; y < Math.min(28, img.getHeight()); y++) {
                        for (int x = 0; x < img.getWidth(); x++) {
                            int px = img.getPixel(x, y);
                            if ((px >>> 24) > 200) {
                                r += (px >> 16) & 0xFF;
                                g += (px >> 8) & 0xFF;
                                b += px & 0xFF;
                                n++;
                            }
                        }
                    }
                    if (n > 0) {
                        color = ((int) (r / n) << 16) | ((int) (g / n) << 8) | (int) (b / n);
                    }
                }
            }
        } catch (Exception ignored) {
            // zostaje kolor farby
        }
        TINTS.put(name, color);
        return color;
    }

    /** Wywolywane zamiast vanillowego renderTooltip kontenera. Zwraca true, gdy podglad sam narysowal podpowiedz. */
    public static boolean render(AbstractContainerScreen<?> screen, Slot hovered, GuiGraphics g, int mx, int my) {
        ContainerTooltipModule self = instance;
        calledThisFrame = true;
        return self != null && self.isEnabled() && self.draw(screen, hovered, g, mx, my);
    }

    private static boolean calledThisFrame;

    /** Konczy klatke ekranu: jesli podpowiedz nie byla jeszcze rysowana (np. brak najechanego slotu), rysuje ja tutaj. */
    public static void renderIfIdle(AbstractContainerScreen<?> screen, Slot hovered, GuiGraphics g, int mx, int my) {
        if (!calledThisFrame) {
            ContainerTooltipModule self = instance;
            if (self != null && self.isEnabled()) {
                self.draw(screen, hovered, g, mx, my);
            }
        }
        calledThisFrame = false;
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
        int rgb = colored.get() ? tint(stack) : -1;

        // wyglad jak vanillowe GUI: szare tlo z fazowaniem, ciemne wglebione sloty; kolor shulkera barwi tlo
        int base = rgb < 0 ? 0xC6C6C6 : rgb;
        int light = 0xFF000000 | mix(base, 0xFFFFFF, 0.55f);
        int dark = 0xFF000000 | mix(base, 0x000000, 0.45f);
        int face = 0xFF000000 | base;
        int slotFace = 0xFF000000 | mix(base, 0x000000, 0.30f);
        Compat.overlayBegin(g);
        int r = 5;
        int end = r;
        rrect(g, x, y, pw, ph, r, 0xFF000000);
        rrect(g, x + 1, y + 1, pw - 2, ph - 2, Math.max(0, r - 1), face);
        g.fill(x + 1 + end, y + 1, x + pw - 1 - end, y + 2, light);
        g.fill(x + 1, y + 1 + end, x + 2, y + ph - 1 - end, light);
        g.fill(x + 1 + end, y + ph - 2, x + pw - 1 - end, y + ph - 1, dark);
        g.fill(x + pw - 2, y + 1 + end, x + pw - 1, y + ph - 1 - end, dark);
        g.drawString(font, stack.getHoverName(), x + PAD, y + PAD - 1, 0xFF404040, false);
        int gx = x + PAD;
        int gy = y + PAD + TITLE_H;
        int hoverCell = -1;
        int total = cols * rows;
        for (int i = 0; i < total; i++) {
            int cx = gx + (i % cols) * CELL;
            int cy = gy + (i / cols) * CELL;
            if (rounded.get()) {
                rrect(g, cx, cy, CELL, CELL, 3, light);
                rrect(g, cx, cy, CELL - 1, CELL - 1, 3, dark);
                rrect(g, cx + 1, cy + 1, CELL - 2, CELL - 2, 2, slotFace);
            } else {
                g.fill(cx, cy, cx + CELL, cy + CELL, light);
                g.fill(cx, cy, cx + CELL - 1, cy + CELL - 1, dark);
                g.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, slotFace);
            }
            if (mx >= cx && mx < cx + CELL && my >= cy && my < cy + CELL) {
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
            if (rounded.get()) {
                rrect(g, cx + 1, cy + 1, CELL - 2, CELL - 2, 2, 0x80FFFFFF);
            } else {
                g.fill(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 0x80FFFFFF);
            }
        }
        Compat.overlayEnd(g);
        if (hoverCell >= 0 && hoverCell < cells.size() && !cells.get(hoverCell).isEmpty()) {
            Compat.itemTooltip(g, font, cells.get(hoverCell), mx, my);
        }
        return true;
    }

    /** Wypelniony prostokat z zaokraglonymi rogami (promien r w pikselach). */
    private static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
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
