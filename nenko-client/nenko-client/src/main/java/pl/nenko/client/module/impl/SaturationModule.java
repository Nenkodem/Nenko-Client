package pl.nenko.client.module.impl;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import pl.nenko.client.module.Module;

import java.io.InputStream;

/**
 * Saturacja jak w AppleSkin: czarna obwodka wokol kazdego kawalka miesa na pasku glodu robi sie zlota
 * w tym stopniu, w jakim masz saturacje (kazda ikona = 2 punkty, polowa ikony = 1 punkt).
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

    public SaturationModule() {
        super("saturation", "Saturation", true);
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

    /** Rysuje zlote obwodki na pasku glodu (wywolywane z HUD, po vanillowym pasku). */
    public void render(GuiGraphics graphics) {
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        if (mc.player.isCreative() || mc.player.isSpectator()) {
            return; // w tych trybach pasek glodu nie jest widoczny
        }
        if (mc.player.getVehicle() instanceof LivingEntity) {
            return; // na wierzchowcu zamiast glodu jest zdrowie wierzchowca
        }

        float saturation = mc.player.getFoodData().getSaturationLevel();
        if (saturation <= 0f) {
            return;
        }
        if (edge == null) {
            edge = loadMask();
        }

        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - 39;

        for (int i = 0; i < 10; i++) {
            float amount = Math.max(0f, Math.min(2f, saturation - i * 2f));
            if (amount <= 0f) {
                break;
            }
            int x0 = right - i * ICON_STEP - ICON;
            // polowa ikony = obwodka tylko po prawej stronie (miesko wypelnia sie od prawej)
            int fromX = amount >= 2f ? 0 : ICON / 2;
            for (int y = 0; y < ICON; y++) {
                int runStart = -1;
                for (int x = fromX; x <= ICON; x++) {
                    boolean on = x < ICON && edge[y][x];
                    if (on && runStart < 0) {
                        runStart = x;
                    } else if (!on && runStart >= 0) {
                        graphics.fill(x0 + runStart, top + y, x0 + x, top + y + 1, GOLD);
                        runStart = -1;
                    }
                }
            }
        }
    }
}
