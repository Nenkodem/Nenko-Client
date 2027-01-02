package pl.nenko.client.module.impl;

import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.Module;

import java.io.InputStream;
import java.util.Locale;

/**
 * Saturacja jak w AppleSkin: czarna obwodka wokol kazdego kawalka miesa na pasku glodu robi sie zlota
 * w tym stopniu, w jakim masz saturacje (kazda ikona = 2 punkty, polowa ikony = 1 punkt).
 * Dodatkowo (Food Info): trzymane jedzenie pokazuje podglad miesek/saturacji/HP, a w ekwipunku
 * podpowiedz pod nazwa. Wszystko w jednym module, z osobnymi przelacznikami w jego ustawieniach.
 * Ksztalt obwodki jest czytany z vanillowej ikony glodu, wiec pasuje takze do paczek zasobow.
 */
public class SaturationModule extends Module {
    private static final int GOLD = 0xFFFFC832;
    private static final int[] COLOR_PRESETS = {GOLD, 0xFFFF5555, 0xFF55FF55, 0xFF55AAFF, 0xFFFF77DD, 0xFFFFFFFF};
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

    /** Obrazek obwodki miesa (tworzony przy pierwszym rysowaniu). */
    private static Identifier edgeTexture;

    private static final Identifier FOOD_FULL =
            Identifier.withDefaultNamespace("textures/gui/sprites/hud/food_full.png");

    /** Czcionka z ikonami miesa (hunger) i saturacji: assets/nenkoclient/font/icons.json. */
    private static final Style ICON_STYLE = pl.nenko.client.Compat.iconStyle();

    private static SaturationModule instance;

    private final BoolSetting barOutline;
    private final ColorSetting color;
    private final BoolSetting heldPreview;
    private final BoolSetting tooltip;

    public SaturationModule() {
        super("saturation", "Saturation", true);
        barOutline = addSetting(new BoolSetting("bar", "Saturation outline", true));
        color = addSetting(new ColorSetting("satcolor", "Saturation color", GOLD, COLOR_PRESETS));
        heldPreview = addSetting(new BoolSetting("held", "Held food preview", true));
        tooltip = addSetting(new BoolSetting("tooltip", "Tooltip", true));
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
        // Czarna obwodka jest w ikonie "food_empty" (pusty pojemnik), a miesko to nalozona na to "food_full".
        // Zlote sa wiec ciemne piksele pojemnika, ktore nie sa przykryte miesem.
        int[][] empty = readIcon("food_empty");
        int[][] full = readIcon("food_full");
        if (empty != null && full != null) {
            boolean[][] dark = new boolean[ICON][ICON];
            boolean any = false;
            for (int y = 0; y < ICON; y++) {
                for (int x = 0; x < ICON; x++) {
                    int e = empty[y][x];
                    int max = Math.max(e & 0xFF, Math.max((e >> 8) & 0xFF, (e >> 16) & 0xFF));
                    boolean covered = (full[y][x] >>> 24) > 0;
                    dark[y][x] = (e >>> 24) > 0 && max < 90 && !covered;
                    any |= dark[y][x];
                }
            }
            if (any) {
                return dark;
            }
        }
        // awaryjnie: krawedz ksztaltu miesa
        boolean[][] mask = new boolean[ICON][ICON];
        for (int y = 0; y < ICON; y++) {
            for (int x = 0; x < ICON; x++) {
                mask[y][x] = FALLBACK[y].charAt(x) == '#';
            }
        }
        boolean[][] result = new boolean[ICON][ICON];
        for (int y = 0; y < ICON; y++) {
            for (int x = 0; x < ICON; x++) {
                if (!mask[y][x]) {
                    continue;
                }
                result[y][x] = x == 0 || y == 0 || x == ICON - 1 || y == ICON - 1
                        || !mask[y][x - 1] || !mask[y][x + 1] || !mask[y - 1][x] || !mask[y + 1][x];
            }
        }
        return result;
    }

    /** Czy pasek glodu jest teraz widoczny (nie w kreatywnym, spectatorze ani na wierzchowcu). */
    public static boolean hungerBarVisible() {
        return mc.player != null && !mc.options.hideGui && !mc.player.isCreative() && !mc.player.isSpectator()
                && !(mc.player.getVehicle() instanceof LivingEntity);
    }

    /** Rysuje obwodki saturacji na pasku glodu (wywolywane z HUD, po vanillowym pasku). */
    public void render(GuiGraphics graphics) {
        if (!barOutline.get() || !hungerBarVisible()) {
            return;
        }
        drawOutline(graphics, mc.player.getFoodData().getSaturationLevel(), color.get());
    }

    /** Koloruje czarna obwodke ikon glodu na podany kolor, tyle ikon, ile wynosi saturacja (2 punkty = 1 ikona). */
    public static void drawOutline(GuiGraphics graphics, float saturation, int color) {
        if (saturation <= 0f) {
            return;
        }
        if (edgeTexture == null) {
            edgeTexture = buildEdgeTexture();
        }

        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - 39;

        // obwodka jest gotowym obrazkiem: jeden quad na ikone zamiast kilkunastu prostokatow
        for (int i = 0; i < 10; i++) {
            float amount = Math.max(0f, Math.min(2f, saturation - i * 2f));
            if (amount <= 0f) {
                break;
            }
            int x0 = right - i * ICON_STEP - ICON;
            // polowa ikony = obwodka tylko po prawej stronie (miesko wypelnia sie od prawej)
            int fromX = amount >= 2f ? 0 : ICON / 2;
            graphics.blit(RenderPipelines.GUI_TEXTURED, edgeTexture, x0 + fromX, top, (float) fromX, 0f,
                    ICON - fromX, ICON, ICON, ICON, color);
        }
    }

    /** Ten sam kolor rozjasniony (podglad jedzenia trzymanego w rece). */
    private static int lighter(int argb) {
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;
        return (r + (255 - r) * 2 / 5) << 16 | (g + (255 - g) * 2 / 5) << 8 | (b + (255 - b) * 2 / 5);
    }

    /** Biala maska obwodki; kolor i przezroczystosc nadaje dopiero rysowanie. */
    private static Identifier buildEdgeTexture() {
        boolean[][] mask = loadMask();
        NativeImage image = new NativeImage(ICON, ICON, false);
        for (int y = 0; y < ICON; y++) {
            for (int x = 0; x < ICON; x++) {
                image.setPixel(x, y, mask[y][x] ? 0xFFFFFFFF : 0);
            }
        }
        return pl.nenko.client.gui.ChatImages.register("food_edge", image).id();
    }

    private static FoodProperties foodOf(ItemStack stack) {
        return stack == null || stack.isEmpty() ? null : stack.get(DataComponents.FOOD);
    }

    private static String num(float value) {
        String s = String.format(Locale.ROOT, "%.1f", value);
        return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s;
    }

    /** Jedna ikona jak na pasku glodu: pusty pojemnik (obwodka), cofniecie i miesko nalozone na niego. */
    private static MutableComponent icon(char overlay, int color) {
        return Component.literal("\ue000").withStyle(ICON_STYLE)
                .append(Component.literal("\ue003").withStyle(ICON_STYLE))
                .append(Component.literal(String.valueOf(overlay)).withStyle(ICON_STYLE.withColor(color)));
    }

    /** Punkty jako ikony: 2 punkty = cala ikona, nieparzysty punkt = polowka (jak na pasku glodu). */
    private static MutableComponent icons(int points, boolean saturation, int color) {
        MutableComponent result = Component.empty();
        for (int i = 0; i < points / 2; i++) {
            result.append(saturation
                    ? Component.literal("\ue004").withStyle(ICON_STYLE.withColor(color))
                    : icon('\ue001', 0xFFFFFF));
        }
        if (points % 2 == 1) {
            result.append(saturation
                    ? Component.literal("\ue005").withStyle(ICON_STYLE.withColor(color))
                    : icon('\ue002', 0xFFFFFF));
        }
        return result;
    }

    private void onTooltip(ItemStack stack, java.util.List<Component> lines) {
        if (!isEnabled() || !tooltip.get() || lines.isEmpty()) {
            return;
        }
        FoodProperties food = foodOf(stack);
        if (food == null) {
            return;
        }
        MutableComponent line = icons(food.nutrition(), false, 0xFFFFFF);
        int sat = Math.round(food.saturation());
        if (sat > 0) {
            line.append(Component.literal("  ")).append(icons(sat, true, color.get() & 0xFFFFFF));
        }
        lines.add(1, line);
    }

    /** Podglad trzymanego jedzenia na pasku glodu (wywolywane z HUD). */
    public static void renderHeld(GuiGraphics graphics) {
        SaturationModule self = instance;
        if (self == null || !self.isEnabled() || !self.heldPreview.get() || !hungerBarVisible()) {
            return;
        }
        FoodProperties food = foodOf(mc.player.getMainHandItem());
        if (food == null) {
            food = foodOf(mc.player.getOffhandItem());
        }
        if (food == null) {
            return;
        }

        int level = mc.player.getFoodData().getFoodLevel();
        float saturation = mc.player.getFoodData().getSaturationLevel();
        int newLevel = Math.min(20, level + food.nutrition());
        float newSaturation = Math.min((float) newLevel, saturation + food.saturation());
        boolean hungerGain = newLevel > level;
        boolean saturationGain = newSaturation > saturation;
        float health = mc.player.getHealth();
        float maxHealth = mc.player.getMaxHealth();
        float healed = Math.min(maxHealth - health,
                Math.max(0f, healingGain(level, saturation, newLevel, newSaturation)));
        if (!hungerGain && !saturationGain && healed <= 0f) {
            return; // nic by sie nie zmienilo
        }

        // plynne pulsowanie: przezroczystosc faluje miedzy ok. 10% a 60% (okres ok. 1,6 s)
        double wave = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 1600.0 * Math.PI * 2.0);
        int alpha = (int) (255 * (0.10 + 0.50 * wave));
        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - 39;

        // miesko, ktore dojdzie po zjedzeniu (od aktualnego poziomu do nowego), polprzezroczyste
        if (hungerGain) {
            int tint = (alpha << 24) | 0xFFFFFF;
            for (int point = level; point < newLevel; point += 2) {
                int x = right - (point / 2) * ICON_STEP - ICON;
                graphics.blit(RenderPipelines.GUI_TEXTURED, FOOD_FULL, x, top, 0f, 0f, ICON, ICON, ICON, ICON, tint);
            }
        }
        // serca, ktore odzyskasz dzieki jedzeniu (regeneracja z sytosci), pulsuja tak samo
        if (healed > 0f) {
            drawHearts(graphics, health, healed, maxHealth, (alpha << 24) | 0xFFFFFF);
        }
        // saturacja po zjedzeniu: polprzezroczysta zlota obwodka (aktualna, pelna, rysuje sie potem na wierzchu)
        if (saturationGain) {
            drawOutline(graphics, newSaturation, (alpha << 24) | lighter(self.color.get()));
        }
    }

    private static int gainLevel = -1;
    private static int gainNewLevel;
    private static float gainSaturation;
    private static float gainNewSaturation;
    private static float gain;

    /** Zysk zdrowia liczony od nowa tylko po zmianie glodu, saturacji albo jedzenia w rece. */
    private static float healingGain(int level, float saturation, int newLevel, float newSaturation) {
        if (level != gainLevel || newLevel != gainNewLevel || saturation != gainSaturation
                || newSaturation != gainNewSaturation) {
            gainLevel = level;
            gainNewLevel = newLevel;
            gainSaturation = saturation;
            gainNewSaturation = newSaturation;
            gain = estimateHealing(newLevel, newSaturation) - estimateHealing(level, saturation);
        }
        return gain;
    }

    /** Szacuje, ile zdrowia odzyska gracz z samej regeneracji przy danym glodzie i saturacji (jak vanillowy FoodData). */
    private static float estimateHealing(int food, float saturation) {
        float health = 0f;
        float exhaustion = 0f;
        for (int guard = 0; guard < 400; guard++) {
            if (saturation > 0f && food >= 20) {
                float used = Math.min(saturation, 6f);
                exhaustion += used;
                health += used / 6f;
            } else if (food >= 18) {
                exhaustion += 6f;
                health += 1f;
            } else {
                break;
            }
            while (exhaustion >= 4f) {
                exhaustion -= 4f;
                if (saturation > 0f) {
                    saturation = Math.max(saturation - 1f, 0f);
                } else {
                    food = Math.max(food - 1, 0);
                }
            }
        }
        return health;
    }

    private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("textures/gui/sprites/hud/heart/full.png");
    private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("textures/gui/sprites/hud/heart/half.png");

    /** Pulsujace serca w miejscu zdrowia, ktore zostanie odzyskane (polowki serc = 1 punkt). */
    private static void drawHearts(GuiGraphics graphics, float health, float healed, float maxHealth, int tint) {
        int rows = (int) Math.ceil(maxHealth / 20f);
        int rowStep = Math.max(10 - (rows - 2), 3);
        int left = graphics.guiWidth() / 2 - 91;
        int top = graphics.guiHeight() - 39;
        int units = (int) Math.floor(health);
        int target = Math.min((int) Math.ceil(maxHealth), (int) Math.floor(health + healed + 0.5f));
        int u = units;
        while (u < target) {
            int index = u / 2;
            int x = left + (index % 10) * ICON_STEP;
            int y = top - (index / 10) * rowStep;
            boolean full = u % 2 == 0 && target - u >= 2;
            graphics.blit(RenderPipelines.GUI_TEXTURED, full || u % 2 == 1 ? HEART_FULL : HEART_HALF,
                    x, y, 0f, 0f, ICON, ICON, ICON, ICON, tint);
            u += full ? 2 : (u % 2 == 1 ? 1 : 1);
        }
    }
}
