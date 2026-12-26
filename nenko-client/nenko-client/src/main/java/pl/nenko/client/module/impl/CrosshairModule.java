package pl.nenko.client.module.impl;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.gui.CrosshairEditorScreen;
import pl.nenko.client.module.ActionSetting;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.NumberSetting;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Wlasny celownik: rysujesz go sam w edytorze (siatka 15x15), do tego wskaznik celu (celownik zmienia kolor,
 * gdy mozna kogos uderzyc) i wskaznik elytry (ikona elytry, gdy masz ja zalozona).
 */
public class CrosshairModule extends Module {
    public static final int N = 15;

    private static final String[] ELYTRA = {
            "XX...........XX",
            "XXX.........XXX",
            "XXXX.......XXXX",
            "XXXXX..X..XXXXX",
            ".XXXXX.X.XXXXX.",
            "..XXXXXXXXXXX..",
            "...XXXXXXXXX...",
            ".....XXXXX.....",
            "......XXX......",
            "......XXX......"};

    private static CrosshairModule instance;

    /** Kontur elytry policzony z tekstury przedmiotu (textures/item/elytra.png), czyli zgodny z aktualnym resource packiem. */
    private static boolean[][] elytraOutline;
    private static boolean elytraTried;

    /** Komorki celownika (ARGB, 0 = puste), wiersz po wierszu. */
    private final int[] grid = new int[N * N];

    private final NumberSetting size;
    private final BoolSetting target;
    private final ColorSetting targetColor;
    private final BoolSetting elytra;
    private final BoolSetting gliding;

    public CrosshairModule() {
        super("crosshair", "Crosshair", false);
        instance = this;
        size = addSetting(new NumberSetting("size", "Pixel size", 1, 6, 1));
        addSetting(new ActionSetting("edit", "Crosshair", "Edit",
                () -> Minecraft.getInstance().setScreen(new CrosshairEditorScreen(Minecraft.getInstance().screen))));
        target = addSetting(new BoolSetting("target", "Target indicator", true));
        targetColor = addSetting(new ColorSetting("targetcolor", "Target color", 0xFFFF3B3B,
                0xFFFF3B3B, 0xFFFF8A00, 0xFFFFE600, 0xFF2ECC71, 0xFF00D8FF, 0xFFFF4DFF, 0xFFFFFFFF));
        targetColor.setVisibleWhen(target::get);
        elytra = addSetting(new BoolSetting("elytra", "Elytra indicator", false));
        gliding = addSetting(new BoolSetting("gliding", "Only while gliding", false));
        gliding.setVisibleWhen(elytra::get);
        resetGrid();
        defaultPending = !Files.exists(file());
        load();
    }

    private boolean defaultPending;

    public static CrosshairModule get() {
        return instance;
    }

    /** Czy vanillowy celownik ma byc ukryty (mixin w Gui). */
    public static boolean replacesVanilla() {
        return instance != null && instance.isEnabled();
    }

    public int get(int x, int y) {
        ensureDefault();
        return grid[y * N + x];
    }

    public void set(int x, int y, int argb) {
        grid[y * N + x] = argb;
    }

    public void clearGrid() {
        java.util.Arrays.fill(grid, 0);
    }

    /** Szary jak vanillowy celownik (ten w grze jest odwracany od tla, wiec wyglada szaro, nie bialo). */
    public static final int GRAY = 0xFFB0B0B0;

    /** Domyslny celownik: ksztalt wzięty z tekstury vanilli (albo zwykly plus, gdy jej nie ma), szary. */
    public void resetGrid() {
        clearGrid();
        if (!loadVanillaShape()) {
            int c = N / 2;
            for (int i = c - 4; i <= c + 4; i++) {
                set(i, c, GRAY);
                set(c, i, GRAY);
            }
        }
    }

    private boolean loadVanillaShape() {
        try {
            var res = Minecraft.getInstance().getResourceManager().getResource(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "textures/gui/sprites/hud/crosshair.png"));
            if (res.isEmpty()) {
                return false;
            }
            try (java.io.InputStream in = res.get().open()) {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(in);
                int ox = (N - img.getWidth()) / 2;
                int oy = (N - img.getHeight()) / 2;
                boolean any = false;
                for (int y = 0; y < img.getHeight(); y++) {
                    for (int x = 0; x < img.getWidth(); x++) {
                        if ((img.getRGB(x, y) >>> 24) > 16 && ox + x >= 0 && oy + y >= 0 && ox + x < N && oy + y < N) {
                            set(ox + x, oy + y, GRAY);
                            any = true;
                        }
                    }
                }
                return any;
            }
        } catch (Exception e) {
            return false;
        }
    }

    /** Przy pierwszym uzyciu bez zapisanego pliku zasoby juz sa wczytane, wiec dopiero wtedy bierzemy ksztalt z vanilli. */
    private void ensureDefault() {
        if (defaultPending) {
            defaultPending = false;
            resetGrid();
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nenkoclient_crosshair.txt");
    }

    public void save() {
        List<String> lines = new ArrayList<>();
        for (int y = 0; y < N; y++) {
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < N; x++) {
                if (x > 0) {
                    sb.append(' ');
                }
                int v = get(x, y);
                sb.append(v == 0 ? "-" : String.format("%08X", v));
            }
            lines.add(sb.toString());
        }
        try {
            Files.write(file(), lines);
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nenko: nie udalo sie zapisac celownika", e);
        }
    }

    private void load() {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(path);
            int[] tmp = new int[N * N];
            for (int y = 0; y < N && y < lines.size(); y++) {
                String[] cells = lines.get(y).trim().split("\\s+");
                for (int x = 0; x < N && x < cells.length; x++) {
                    tmp[y * N + x] = cells[x].equals("-") ? 0 : (int) Long.parseLong(cells[x], 16);
                }
            }
            System.arraycopy(tmp, 0, grid, 0, grid.length);
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko: nie udalo sie wczytac celownika", e);
        }
    }

    private static void loadElytraOutline() {
        elytraTried = true;
        try {
            var res = Minecraft.getInstance().getResourceManager()
                    .getResource(net.minecraft.resources.Identifier.fromNamespaceAndPath("minecraft", "textures/item/elytra.png"));
            if (res.isEmpty()) {
                return;
            }
            try (java.io.InputStream in = res.get().open()) {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(in);
                int w = img.getWidth();
                int h = img.getHeight();
                boolean[][] solid = new boolean[h][w];
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        solid[y][x] = (img.getRGB(x, y) >>> 24) > 16;
                    }
                }
                boolean[][] edge = new boolean[h][w];
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        if (!solid[y][x]) {
                            continue;
                        }
                        edge[y][x] = x == 0 || y == 0 || x == w - 1 || y == h - 1
                                || !solid[y][x - 1] || !solid[y][x + 1] || !solid[y - 1][x] || !solid[y + 1][x];
                    }
                }
                elytraOutline = edge;
            }
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko: nie udalo sie wczytac tekstury elytry", e);
        }
    }

    private static boolean wearingElytra(Minecraft mc) {
        return mc.player.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
    }

    private static boolean aimingAtTarget(Minecraft mc) {
        Entity e = mc.crosshairPickEntity;
        return e != null && e.isAlive() && e.isAttackable();
    }

    /** Rysuje celownik na srodku ekranu (wywolywane z HUD). */
    public static void render(GuiGraphics graphics) {
        CrosshairModule m = instance;
        if (m == null || !m.isEnabled()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.getCameraType().isFirstPerson() || mc.player.isSpectator()) {
            return;
        }
        m.ensureDefault();
        boolean showElytra = m.elytra.get() && wearingElytra(mc) && (!m.gliding.get() || mc.player.isFallFlying());
        boolean targeting = m.target.get() && aimingAtTarget(mc);
        int tint = m.targetColor.get() | 0xFF000000;
        int s = m.size.get();
        int x0 = (graphics.guiWidth() - N * s) / 2;
        int y0 = (graphics.guiHeight() - N * s) / 2;
        if (showElytra) {
            if (!elytraTried) {
                loadElytraOutline();
            }
            int color = targeting ? tint : GRAY;
            if (elytraOutline != null) {
                int h = elytraOutline.length;
                int w = elytraOutline[0].length;
                float ps = s * 16f / w;
                int ox = (graphics.guiWidth() - Math.round(w * ps)) / 2;
                int oy = (graphics.guiHeight() - Math.round(h * ps)) / 2;
                // sasiednie piksele w wierszu jako jeden pasek
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        if (!elytraOutline[y][x]) {
                            continue;
                        }
                        int end = x + 1;
                        while (end < w && elytraOutline[y][end]) {
                            end++;
                        }
                        graphics.fill(ox + Math.round(x * ps), oy + Math.round(y * ps),
                                ox + Math.round(end * ps), oy + Math.round((y + 1) * ps), color);
                        x = end - 1;
                    }
                }
                return;
            }
            int top = (N - ELYTRA.length) / 2;
            for (int y = 0; y < ELYTRA.length; y++) {
                for (int x = 0; x < N; x++) {
                    if (ELYTRA[y].charAt(x) == 'X') {
                        int end = x + 1;
                        while (end < N && ELYTRA[y].charAt(end) == 'X') {
                            end++;
                        }
                        int py = y0 + (y + top) * s;
                        graphics.fill(x0 + x * s, py, x0 + end * s, py + s, color);
                        x = end - 1;
                    }
                }
            }
            return;
        }
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                int c = m.get(x, y);
                if (c == 0) {
                    continue;
                }
                // sasiednie piksele tego samego koloru rysujemy jednym paskiem
                int end = x + 1;
                while (end < N && m.get(end, y) == c) {
                    end++;
                }
                if (targeting) {
                    c = (c & 0xFF000000) | (tint & 0x00FFFFFF);
                }
                int py = y0 + y * s;
                graphics.fill(x0 + x * s, py, x0 + end * s, py + s, c);
                x = end - 1;
            }
        }
    }
}
