package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.HudWidget;

/**
 * Armor HUD: hełm, kurtka, spodnie i buty w jednym rzedzie. Domyslnie stoi tuz obok slotu offhand
 * (po jego lewej stronie), ale mozna go przeciagnac gdziekolwiek w edytorze HUD.
 */
public class ArmorHudWidget extends HudWidget {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Okienka takie jak w hotbarze: kazde ma 20 px, a ramki sasiednich sie lacza. */
    private static final Identifier HOTBAR = Identifier.withDefaultNamespace("textures/gui/sprites/hud/hotbar.png");
    private static final int CELL = 20;
    private static final int WIDTH = CELL * SLOTS.length + 2;
    private static final int HEIGHT = 22;
    /** Odstep od slotu offhand (taki "oddech" jak miedzy offhandem a hotbarem). */
    private static final int GAP = 4;
    /** Pozycja "jeszcze nie ustawiona" - wyliczana na podstawie rozmiaru ekranu. */
    private static final int UNSET = -10000;

    private final BoolSetting bars;
    private final BoolSetting hideWhenEmpty;

    public ArmorHudWidget() {
        super("armor", "Armor HUD", false, UNSET, UNSET, 1.0f);
        bars = addSetting(new BoolSetting("bars", "Durability bars", true));
        hideWhenEmpty = addSetting(new BoolSetting("hideempty", "Hide when no armor", true));
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    /** Domyslne miejsce: po lewej od slotu offhand, na wysokosci hotbaru. */
    @Override
    public void clamp(int screenWidth, int screenHeight) {
        if (getX() == UNSET || getY() == UNSET) {
            // hotbar zaczyna sie 91 px na lewo od srodka, a slot offhand ma 29 px szerokosci
            int x = screenWidth / 2 - 91 - 29 - GAP - scaledWidth();
            int y = screenHeight - scaledHeight();
            setPosition(x, y);
        }
        super.clamp(screenWidth, screenHeight);
    }

    private boolean hasAnyArmor() {
        if (mc.player == null) {
            return false;
        }
        for (EquipmentSlot slot : SLOTS) {
            if (!mc.player.getItemBySlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean shouldRender() {
        return !hideWhenEmpty.get() || hasAnyArmor();
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        for (int i = 0; i < SLOTS.length; i++) {
            int slotX = i * CELL;
            // ostatnie okienko bierzemy z prawego konca hotbaru (z zamykajaca ramka), pozostale z lewego
            float u = i == SLOTS.length - 1 ? 160f : 0f;
            graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, slotX, 0, u, 0f, 22, 22, 22, 22, 182, 22);
        }
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(SLOTS[i]);
            if (stack.isEmpty()) {
                continue;
            }
            int x = i * CELL + 3;
            int y = 3;
            graphics.renderItem(stack, x, y);
            if (bars.get()) {
                graphics.renderItemDecorations(mc.font, stack, x, y);
            }
        }
    }
}
