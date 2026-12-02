package pl.nenko.client;

import net.minecraft.client.gui.GuiGraphics;

import java.util.Map;

/** Wlasne ikony 9x9 pikseli rysowane kodem (bez plikow graficznych). */
public final class Icons {
    public static final int SIZE = 9;

    private static final Map<String, String[]> PATTERNS = Map.of(
            // oko (freelook)
            "freelook", new String[]{
                    ".........",
                    "..#####..",
                    ".#.....#.",
                    "#..###..#",
                    "#.#####.#",
                    "#..###..#",
                    ".#.....#.",
                    "..#####..",
                    "........."},
            // plakietka z nickiem (own nametag)
            "nametag", new String[]{
                    ".........",
                    "#########",
                    "#.......#",
                    "#.#.#.#.#",
                    "#.......#",
                    "#########",
                    "....#....",
                    "...###...",
                    "........."},
            // udko (saturacja)
            "saturation", new String[]{
                    "..#####..",
                    ".#######.",
                    "#########",
                    "#########",
                    ".#######.",
                    "..#####..",
                    "...###...",
                    "..#...#..",
                    ".##...##."},
            // TNT z lontem
            "tnt", new String[]{
                    "......#.#",
                    ".....#.#.",
                    "#########",
                    "#.......#",
                    "#.#####.#",
                    "#...#...#",
                    "#...#...#",
                    "#.......#",
                    "#########"},
            // wykres slupkowy
            "fps", new String[]{
                    ".........",
                    ".......#.",
                    ".......#.",
                    "...#...#.",
                    "...#.#.#.",
                    ".#.#.#.#.",
                    ".#.#.#.#.",
                    ".#.#.#.#.",
                    "#########"},
            // kursor myszy
            "cps", new String[]{
                    "#........",
                    "##.......",
                    "###......",
                    "####.....",
                    "#####....",
                    "######...",
                    "#####....",
                    "##.##....",
                    "#...##..."},
            // sila sygnalu
            "ping", new String[]{
                    ".........",
                    ".........",
                    "......##.",
                    "......##.",
                    "...##.##.",
                    "...##.##.",
                    "##.##.##.",
                    "##.##.##.",
                    "##.##.##."},
            // klawisze
            "keystrokes", new String[]{
                    ".........",
                    "...###...",
                    "...#.#...",
                    "...###...",
                    ".........",
                    "#########",
                    "#.##.##.#",
                    "#########",
                    "........."},
            // lupa
            "zoom", new String[]{
                    "..####...",
                    ".#....#..",
                    "#......#.",
                    "#......#.",
                    "#......#.",
                    ".#....#..",
                    "..####.#.",
                    ".......##",
                    "........#"},
            // slonce
            "fullbright", new String[]{
                    "....#....",
                    ".#..#..#.",
                    "..#####..",
                    "..#####..",
                    "#.#####.#",
                    "..#####..",
                    "..#####..",
                    ".#..#..#.",
                    "....#...."}
    );

    private Icons() {
    }

    /** Rysuje ikone modulu o podanym id; pixel = wielkosc jednego "piksela" ikony. */
    public static void draw(GuiGraphics graphics, String id, int x, int y, int pixel, int color) {
        String[] rows = PATTERNS.get(id);
        if (rows == null) {
            return;
        }
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) == '#') {
                    int px = x + col * pixel;
                    int py = y + row * pixel;
                    graphics.fill(px, py, px + pixel, py + pixel, color);
                }
            }
        }
    }
}
