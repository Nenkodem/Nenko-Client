package pl.nenko.client.module.impl;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.Module;

import java.io.InputStream;

/**
 * Saturacja jak w AppleSkin: czarna obwodka wokol kazdego kawalka miesa na pasku glodu robi sie zlota
 * w tym stopniu, w jakim masz saturacje (kazda ikona = 2 punkty, polowa ikony = 1 punkt).
 * Dodatkowo (Food Info): trzymane jedzenie pokazuje podglad miesek/saturacji/HP, a w ekwipunku
 * podpowiedz pod nazwa. Wszystko w jednym module, z osobnymi przelacznikami w jego ustawieniach.
 * Ksztalt obwodki jest czytany z vanillowej ikony glodu, wiec pasuje takze do paczek zasobow.
 */
public class SaturationModule extends Module {
    private static final int GOLD = 0xFFFFC832;
    private static final int ICON = 9;
    private static final int ICON_STEP = 8;

    /** Awaryjny ksztalt miesa (gdyby nie dalo sie wczytac ikony glodu). */
    private static final String[] FALLBACK = {
            "....###..",
            "...#####.",
            "..#######",
            "..#######",
            "..#######",
            "...#####.",
            "..###....",
            ".###.....",
            "##......."};

    /** Piksele ikony, ktore leza na krawedzi ksztaltu miesa (true = obwodka). */
    private static boolean[][] edge;

    private static final Identifier FOOD_FULL =
            Identifier.withDefaultNamespace("textures/gui/sprites/hud/food_full.png");
    private static final int PREVIEW_GOLD = 0xFFFFE680;
    private static final Identifier FOOD_ICON_FONT =
            Identifier.fromNamespaceAndPath("nenkoclient", "food_icons");
    private static final String FOOD_GLYPH = "\uE000";

    private static SaturationModule instance;

    private final BoolSetting barOutline;
    private final BoolSetting heldHunger;
    private final BoolSetting heldSaturation;
    private final BoolSetting tooltip;

    public SaturationModule() {
        super("saturation", "Saturation", true);
        barOutline = addSetting(new BoolSetting("bar", "Gold saturation outline", true));
        heldHunger = addSetting(new BoolSetting("heldhunger", "Held: hunger preview", true));
        heldSaturation = addSetting(new BoolSetting("heldsat", "Held: saturation preview", true));
        tooltip = addSetting(new BoolSetting("tooltip", "Tooltip: hunger + saturation", true));
        instance = this;
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> onTooltip(stack, lines));
    }

    /** Wczytuje vanillowa ikone 9x9 jako tablice kolorow [y][x] (null, jesli sie nie da). */
    private static int[][] readIcon(String name) {
        try {
            Identifier id = Identifier.withDefaultNamespace("textures/gui/sprites/hud/" + name + ".png");
            var resource = mc.getResourceManager().getResource(id);
            if (resource.isEmpty()) {
                return null;
            }
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                if (image.getWidth() != ICON || image.getHeight() != ICON) {
                    return null;
                }
                int[][] pixels = new int[ICON][ICON];
                for (int y = 0; y < ICON; y++) {
                    for (int x = 0; x < ICON; x++) {
                        pixels[y][x] = image.getPixel(x, y);
                    }
                }
                return pixels;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static boolean[][] loadMask() {
