package pl.nenko.client.gui;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Map;

/** Male ikony pixel-art w stylu Minecrafta (z cieniem jak w tekscie). Znaki: X kolor, h jasny, '.' puste. */
public final class PixelIcons {
    private static final Map<String, String[]> BASE = Map.of(
            "rec", new String[]{
                    "...XXXXX...",
                    "..XhhXXXX..",
                    ".XhXXXXXXX.",
                    "XhXXXXXXXXX",
                    "XXXXXXXXXXX",
                    "XXXXXXXXXXX",
                    "XXXXXXXXXXX",
                    "XXXXXXXXXXX",
                    ".XXXXXXXXX.",
                    "..XXXXXXX..",
                    "...XXXXX..."},
            "pause", new String[]{
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs",
                    "hXs..hXs"},
            "resume", new String[]{
                    "hs......",
                    "hXs.....",
                    "hXXs....",
                    "hXXXs...",
                    "hXXXXs..",
                    "hXXXXXs.",
                    "hXXXXs..",
                    "hXXXs...",
                    "hXXs....",
                    "hXs.....",
                    "hs......"},
            "save", new String[]{
                    "XXXXXXXXX.",
                    "X.XXXXX.XX",
                    "X.XXXXX.XX",
                    "X.XXXXX.XX",
                    "X.......XX",
                    "X.......XX",
                    "X.XXXXX.XX",
                    "X.XXXXX.XX",
                    "XXXXXXXXXX"},
            "trash", new String[]{
                    "...XXXX...",
                    "XXXXXXXXXX",
                    "..........",
                    ".XXXXXXXX.",
                    ".XX.XX.XX.",
                    ".XX.XX.XX.",
                    ".XX.XX.XX.",
                    ".XX.XX.XX.",
                    ".XX.XX.XX.",
                    ".XXXXXXXX."},
            "slow", new String[]{
                    "...X...X",
                    "..XX..XX",
                    ".XXX.XXX",
                    "XXXXXXXX",
                    ".XXX.XXX",
                    "..XX..XX",
                    "...X...X"},
            "fast", new String[]{
                    "X...X...",
                    "XX..XX..",
                    "XXX.XXX.",
                    "XXXXXXXX",
                    "XXX.XXX.",
                    "XX..XX..",
                    "X...X..."},
            "cam", new String[]{
                    "...XXXXX...",
                    ".XX.....XX.",
                    "XX..XXX..XX",
                    "XX..XXX..XX",
                    ".XX.....XX.",
                    "...XXXXX..."},
            "list", new String[]{
                    "XXXXXXXX....",
                    "XXXXXXXX..XX",
                    "XXXXXXXX.XXX",
                    "XXXXXXXXXXXX",
                    "XXXXXXXXXXXX",
                    "XXXXXXXX.XXX",
                    "XXXXXXXX..XX",
                    "XXXXXXXX....",
                    "............"});

    private static final Map<String, String[]> ICONS = BASE;

    /** Gladkie ikony z atlasu textures/gui/icons.png (64 px na ikone, 4 w rzedzie). */
    private static final net.minecraft.resources.Identifier ATLAS = net.minecraft.resources.Identifier.fromNamespaceAndPath(
            pl.nenko.client.NenkoClient.MOD_ID, "textures/gui/icons.png");
    private static final java.util.List<String> ATLAS_NAMES = java.util.List.of(
            "phone", "video", "send", "mic", "slash", "trash", "up", "down", "hangup", "speaker");

    private static void atlas(GuiGraphics g, String cell, int x, int y, int size, int tint) {
        int i = ATLAS_NAMES.indexOf(cell);
        int s = Math.round(size * 0.78f);
        int ox = x + (size - s) / 2;
        int oy = y + (size - s) / 2;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, pl.nenko.client.Theme.tex(ATLAS), ox, oy, (float) ((i % 4) * 64),
                (float) ((i / 4) * 64), s, s, 64, 64, 256, 192, tint);
    }

    private PixelIcons() {
    }

    /** Przycisk z samą ikoną (w miejscu napisu). */
    public static void button(GuiGraphics g, int x, int y, int w, int h, String icon, boolean hover, boolean active) {
        Ui.button(g, x, y, w, h, "", hover && active);
        draw(g, icon, x + (w - h) / 2, y, h, active);
    }

    /** Rysuje ikone wysrodkowana w kwadracie (x, y, size). */
    public static void draw(GuiGraphics g, String name, int x, int y, int size, boolean active) {
        int white = active ? 0xFFF2F2F2 : 0xFF8A8A8A;
        switch (name) {
            case "phone", "video", "send", "mic", "trash", "up", "down", "speaker" -> {
                atlas(g, name, x, y, size, white);
                return;
            }
            case "micoff" -> {
                atlas(g, "mic", x, y, size, active ? 0xFFB8B8B8 : 0xFF707070);
                atlas(g, "slash", x, y, size, 0xFFE63C3C);
                return;
            }
            case "speakeroff" -> {
                atlas(g, "speaker", x, y, size, active ? 0xFFB8B8B8 : 0xFF707070);
                atlas(g, "slash", x, y, size, 0xFFE63C3C);
                return;
            }
            case "videooff" -> {
                atlas(g, "video", x, y, size, active ? 0xFFB8B8B8 : 0xFF707070);
                atlas(g, "slash", x, y, size, 0xFFE63C3C);
                return;
            }
            case "accept" -> {
                atlas(g, "phone", x, y, size, active ? 0xFF3DDC84 : 0xFF6A8A78);
                return;
            }
            case "hangup" -> {
                atlas(g, "hangup", x, y, size, active ? 0xFFE63C3C : 0xFF8A6A6A);
                return;
            }
            default -> {
            }
        }
        String[] rows = ICONS.get(name);
        if (rows == null) {
            return;
        }
        int w = rows[0].length();
        int h = rows.length;
        int ox = x + (size - w) / 2;
        int oy = y + (size - h) / 2;
        boolean red = "rec".equals(name) || "hangup".equals(name);
        int main = active ? (red ? 0xFFE63C3C : "accept".equals(name) ? 0xFF3DDC84 : 0xFFF2F2F2) : 0xFF8A8A8A;
        int shade = active ? 0xFFB4B4B4 : 0xFF707070;
        int light = active ? (red ? 0xFFFF9090 : 0xFFFFFFFF) : 0xFF9A9A9A;
        for (int pass = 0; pass < 2; pass++) {
            for (int r = 0; r < h; r++) {
                for (int c = 0; c < w; c++) {
                    char ch = rows[r].charAt(c);
                    if (ch == '.') {
                        continue;
                    }
                    if (pass == 0) {
                        g.fill(ox + c + 1, oy + r + 1, ox + c + 2, oy + r + 2, 0xFF2B2B2B);
                    } else {
                        g.fill(ox + c, oy + r, ox + c + 1, oy + r + 1, ch == 'h' ? light : ch == 's' ? shade : ch == 'r' ? 0xFFE63C3C : main);
                    }
                }
            }
        }
    }
}
