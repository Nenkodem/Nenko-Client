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
    private static final int GAP = 12;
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

    /** Domyslne miejsce (dopoki gracz nie przesunie): po lewej od slotu offhand, na wysokosci hotbaru. */
    @Override
    public int getX() {
        if (getRawX() == UNSET) {
            // hotbar zaczyna sie 91 px na lewo od srodka, a slot offhand ma 29 px szerokosci
            return clampX(screenWidth() / 2 - 91 - 29 - GAP - scaledWidth());
        }
        return super.getX();
    }

    @Override
    public int getY() {
        if (getRawY() == UNSET) {
            return clampY(screenHeight() - scaledHeight());
        }
        return super.getY();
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
        // tlo wycinamy z hotbaru jako jeden ciagly pasek: pierwsze 4 okienka (80 px) + zamykajaca ramka (2 px)
        int body = CELL * SLOTS.length;
        graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, 0, 0, 0f, 0f, body, 22, body, 22, 182, 22);
        graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, body, 0, 180f, 0f, 2, 22, 2, 22, 182, 22);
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
