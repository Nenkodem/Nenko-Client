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

    private static final Map<String, String[]> ICONS = new java.util.HashMap<>(BASE);

    private static String[] flip(String[] rows) {
        String[] out = new String[rows.length];
        for (int i = 0; i < rows.length; i++) {
            out[i] = rows[rows.length - 1 - i];
        }
        return out;
    }

    static {
        String[] phone = {
                ".XXX.......",
                "XXXXX......",
                "XXXXX......",
                ".XXXX......",
                "..XXXX.....",
                "...XXXX....",
                "....XXXXX..",
                ".....XXXXXX",
                "......XXXXX",
                ".......XXX."};
        ICONS.put("phone", phone);
        ICONS.put("accept", phone);
        ICONS.put("hangup", flip(phone));
        ICONS.put("video", new String[]{
                "XXXXXXXX...X",
                "XXXXXXXX..XX",
                "XXXXXXXX.XXX",
                "XXXXXXXXXXXX",
                "XXXXXXXX.XXX",
                "XXXXXXXX..XX",
                "XXXXXXXX...X"});
        ICONS.put("send", new String[]{
                "X..........",
                "XXX........",
                "XXXXX......",
                "XXXXXXX....",
                "XXXXXXXXX..",
                "hhhhhhhhhhh",
                "XXXXXXXXX..",
                "XXXXXXX....",
                "XXXXX......",
                "XXX........",
                "X.........."});
        String[] mic = {
                "..XXX..",
                "..XXX..",
                "..XXX..",
                "..XXX..",
                "..XXX..",
                "X.XXX.X",
                "X.XXX.X",
                ".XXXXX.",
                "...X...",
                "...X...",
                ".XXXXX."};
        ICONS.put("mic", mic);
        String[] off = new String[mic.length];
        for (int r = 0; r < mic.length; r++) {
            char[] row = mic[r].toCharArray();
            int c = Math.round(r * 6f / 10f);
            row[c] = 'r';
            if (c + 1 < row.length) {
                row[c + 1] = 'r';
            }
            off[r] = new String(row);
        }
        ICONS.put("micoff", off);
        ICONS.put("down", new String[]{
                "X.......X",
                ".X.....X.",
                "..X...X..",
                "...X.X...",
                "....X...."});
        ICONS.put("up", flip(ICONS.get("down")));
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
