package pl.nenko.client.gui;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Map;

/** Male ikony pixel-art w stylu Minecrafta (z cieniem jak w tekscie). Znaki: X kolor, h jasny, '.' puste. */
public final class PixelIcons {
    private static final Map<String, String[]> ICONS = Map.of(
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
            "stop", new String[]{
                    "hhhhhhhhh",
                    "hXXXXXXXs",
                    "hXXXXXXXs",
                    "hXXXXXXXs",
                    "hXXXXXXXs",
                    "hXXXXXXXs",
                    "hXXXXXXXs",
                    "hXXXXXXXs",
                    "sssssssss"},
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

    private PixelIcons() {
    }

    /** Rysuje ikone wysrodkowana w kwadracie (x, y, size). */
    public static void draw(GuiGraphics g, String name, int x, int y, int size, boolean active) {
        String[] rows = ICONS.get(name);
        if (rows == null) {
            return;
        }
        int w = rows[0].length();
        int h = rows.length;
        int ox = x + (size - w) / 2;
        int oy = y + (size - h) / 2;
        int main = active ? ("rec".equals(name) ? 0xFFE63C3C : 0xFFF2F2F2) : 0xFF8A8A8A;
        int shade = active ? 0xFFB4B4B4 : 0xFF707070;
        int light = active ? ("rec".equals(name) ? 0xFFFF9090 : 0xFFFFFFFF) : 0xFF9A9A9A;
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
                        g.fill(ox + c, oy + r, ox + c + 1, oy + r + 1, ch == 'h' ? light : ch == 's' ? shade : main);
                    }
                }
            }
        }
    }
}
