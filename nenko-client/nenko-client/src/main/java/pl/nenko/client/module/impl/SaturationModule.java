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

    private static boolean[][] loadMask() {
        boolean[][] dark = new boolean[ICON][ICON];
        boolean loaded = false;
        try {
            Identifier id = Identifier.withDefaultNamespace("textures/gui/sprites/hud/food_full.png");
            var resource = mc.getResourceManager().getResource(id);
            if (resource.isPresent()) {
                try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                    if (image.getWidth() == ICON && image.getHeight() == ICON) {
                        for (int y = 0; y < ICON; y++) {
                            for (int x = 0; x < ICON; x++) {
                                int argb = image.getPixel(x, y);
                                int alpha = argb >>> 24;
                                // ciemny piksel (czarna obwodka); kolejnosc kanalow nie ma tu znaczenia
                                int max = Math.max(argb & 0xFF, Math.max((argb >> 8) & 0xFF, (argb >> 16) & 0xFF));
                                dark[y][x] = alpha > 0 && max < 90;
                            }
                        }
                        loaded = true;
                    }
                }
            }
        } catch (Exception ignored) {
            // uzyjemy ksztaltu awaryjnego
        }
        if (loaded) {
            return dark;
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
