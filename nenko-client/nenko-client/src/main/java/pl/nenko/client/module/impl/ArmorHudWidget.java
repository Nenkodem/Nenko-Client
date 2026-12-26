package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.NumberSetting;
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
    /** Kroki pionowego ukladu: komorki zachodza na siebie o 1 px, zeby ramki sie lacza. */
    private static final int V_PITCH = 21;
    private static final int TEXT_ROW = 10;
    private static final int TEXT_COL = 32;
    /** Odstep od slotu offhand (taki "oddech" jak miedzy offhandem a hotbarem). */
    private static final int GAP = 12;
    /** Pozycja "jeszcze nie ustawiona" - wyliczana na podstawie rozmiaru ekranu. */
    private static final int UNSET = -10000;

    private final BoolSetting bars;
    private final BoolSetting hideWhenEmpty;
    private final ChoiceSetting orientation;
    private final BoolSetting durability;
    private final BoolSetting colored;
    private final NumberSetting threshold;

    public ArmorHudWidget() {
        super("armor", "Armor HUD", false, UNSET, UNSET, 1.0f);
        bars = addSetting(new BoolSetting("bars", "Durability bars", true));
        hideWhenEmpty = addSetting(new BoolSetting("hideempty", "Hide when no armor", true));
        orientation = addSetting(new ChoiceSetting("orientation", "Orientation",
                new int[] {0, 1}, new String[] {"Horizontal", "Vertical"}, 0));
        durability = addSetting(new BoolSetting("durability", "Show durability", false));
        colored = addSetting(new BoolSetting("colored", "Color by durability", false));
        colored.setVisibleWhen(durability::get);
        threshold = addSetting(new NumberSetting("threshold", "Starts turning red below (%)", 5, 100, 60));
        threshold.setVisibleWhen(() -> durability.get() && colored.get());
    }

    private boolean vertical() {
        return orientation.get() == 1;
    }

    private boolean showDurability() {
        return durability.get();
    }

    @Override
    public int getWidth() {
        if (vertical()) {
            return 22 + (showDurability() ? TEXT_COL : 0);
        }
        return WIDTH;
    }

    @Override
    public int getHeight() {
        if (vertical()) {
            return V_PITCH * SLOTS.length + 1;
        }
        return HEIGHT + (showDurability() ? TEXT_ROW : 0);
    }

    /** Domyslne miejsce (dopoki gracz nie przesunie): po lewej od slotu offhand, na wysokosci hotbaru. */
    @Override
    public int getX() {
        if (getRawX() == UNSET) {
            // hotbar zaczyna sie 91 px na lewo od srodka, a slot offhand ma 29 px szerokosci
            return clampX(screenWidth() / 2 - Math.round((91 + 29) * pl.nenko.client.gui.FixedScale.vanillaUnit())
                    - GAP - scaledWidth());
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
        boolean vert = vertical();
        boolean text = showDurability();
        int top = !vert && text ? TEXT_ROW : 0;
        int body = CELL * SLOTS.length;
        if (!vert) {
            // tlo wycinamy z hotbaru jako jeden ciagly pasek: pierwsze 4 okienka (80 px) + zamykajaca ramka (2 px)
            graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, 0, top, 0f, 0f, body, 22, body, 22, 182, 22);
            graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, body, top, 180f, 0f, 2, 22, 2, 22, 182, 22);
        } else {
            for (int i = 0; i < SLOTS.length; i++) {
                int y = i * V_PITCH;
                graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, 0, y, 0f, 0f, CELL, 22, CELL, 22, 182, 22);
                graphics.blit(RenderPipelines.GUI_TEXTURED, HOTBAR, CELL, y, 180f, 0f, 2, 22, 2, 22, 182, 22);
            }
        }
        for (int i = 0; i < SLOTS.length; i++) {
            ItemStack stack = mc.player == null ? ItemStack.EMPTY : mc.player.getItemBySlot(SLOTS[i]);
            if (stack.isEmpty()) {
                continue;
            }
            int x = vert ? 3 : i * CELL + 3;
            int y = vert ? i * V_PITCH + 3 : top + 3;
            graphics.renderItem(stack, x, y);
            if (bars.get()) {
                graphics.renderItemDecorations(mc.font, stack, x, y);
            }
            if (text && stack.isDamageableItem()) {
                int max = stack.getMaxDamage();
                int left = max - stack.getDamageValue();
                String label = String.valueOf(left);
                int color = 0xFFFFFFFF;
                if (colored.get()) {
                    float pct = left * 100f / Math.max(1, max);
                    color = gradient((threshold.get() - pct) / Math.max(1f, threshold.get()));
                }
                if (vert) {
                    graphics.drawString(mc.font, label, 26, i * V_PITCH + (22 - 8) / 2, color);
                } else {
                    graphics.drawString(mc.font, label, i * CELL + 1 + (CELL - mc.font.width(label)) / 2, 1, color);
                }
            }
        }
    }
}
