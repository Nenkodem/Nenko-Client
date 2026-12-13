package pl.nenko.client.module;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Jeden waypoint. Pola publiczne, bo sa zapisywane do JSON-a (nenkoclient-waypoints.json). */
public class Waypoint {
    public String world = "";
    /** Wymiar, np. minecraft:overworld, minecraft:the_nether, minecraft:the_end. */
    public String dimension = "minecraft:overworld";
    public String name = "Waypoint";
    public int x;
    public int y;
    public int z;
    /** Id przedmiotu uzytego jako ikona (np. minecraft:diamond); puste = zwykly znacznik w kolorze waypointu. */
    public String icon = "";
    public int color = 0xFF2ECC71;
    public boolean visible = true;
    /** Ukrywanie tego waypointu, gdy gracz jest blizej niz nearDistance blokow. */
    /** Waypoint smierci - znika sam, gdy gracz do niego podejdzie. */
    public boolean death = false;
    /** Dodatkowe podswietlane bloki (x,y,z po kolei), oprocz glownego x,y,z. */
    public int[] blocks = new int[0];
    /** Zablokowany waypoint nie usuwa sie przyciskiem "usun wszystkie" ani automatycznie. */
    public boolean locked = false;
    /** Rozmiar ikony w procentach (100 = normalny). */
    public int size = 100;
    public boolean showName = true;
    /** Czy rysowac ikone i odleglosc (w kreatorze mozna je usunac i dodac z powrotem). */
    public boolean showIcon = true;
    public boolean showDistance = true;
    /** Rozmiar napisow (nazwa, odleglosc) w procentach. */
    public int textSize = 100;
    public boolean hideNear = false;
    public int nearDistance = 10;

    private transient String cachedFor;
    private transient ItemStack cachedStack = ItemStack.EMPTY;
    private transient VoxelShape cachedShape;
    private transient int shapeLen = -1;
    private transient int shapeX;
    private transient int shapeY;
    private transient int shapeZ;

    public Waypoint() {
    }

    private static final String[] SKULL = {
            "................",
            ".....XXXXXX.....",
            "...XXXXXXXXXX...",
            "..XXXXXXXXXXXX..",
            "..XXXXXXXXXXXX..",
            ".XXXXXXXXXXXXXX.",
            ".XXooooXXooooXX.",
            ".XXooooXXooooXX.",
            ".XXooooXXooooXX.",
            ".XXXooXXXXooXXX.",
            "..XXXXXooXXXXX..",
            "...XXXXooXXXX...",
            "....XXXXXXXX....",
            "....XoXXoXXX....",
            "....XoXXoXXX....",
            ".....XXXXXX....."};

    /** Ikona czaszki (smierc): rysowana z pikseli, to nie przedmiot. */
    public boolean isSkull() {
        return "nenko:skull".equals(icon) || (death && "minecraft:skeleton_skull".equals(icon));
    }

    public static void drawSkull(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < SKULL.length; row++) {
            String line = SKULL[row];
            for (int col = 0; col < line.length(); col++) {
                char c = line.charAt(col);
                if (c == 'X') {
                    graphics.fill(x + col, y + row, x + col + 1, y + row + 1, col > 8 && row > 3 ? 0xFFC9C9C9 : 0xFFF0F0F0);
                } else if (c == 'o') {
                    graphics.fill(x + col, y + row, x + col + 1, y + row + 1, 0xFF1E1E1E);
                }
            }
        }
    }

    /** Przedmiot ikony (pusty stack, gdy ikona nie jest ustawiona albo przedmiot nie istnieje). */
    public ItemStack stack() {
        if (icon == null || icon.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (!icon.equals(cachedFor)) {
            cachedFor = icon;
            cachedStack = resolve(icon);
        }
        return cachedStack;
    }

    /** Polaczony obrys wszystkich blokow waypointu (wspolrzedne wzgledem x,y,z); liczony raz i trzymany w cache. */
    public VoxelShape shape() {
        if (cachedShape == null || shapeLen != blocks.length || shapeX != x || shapeY != y || shapeZ != z) {
            cachedShape = buildShape(x, y, z, blocks);
            shapeLen = blocks.length;
            shapeX = x;
            shapeY = y;
            shapeZ = z;
        }
        return cachedShape;
    }

    /** Laczy blok w (ox,oy,oz) i bloki z listy (x,y,z po kolei) w jeden ksztalt - styki bloków nie maja wlasnych krawedzi. */
    public static VoxelShape buildShape(int ox, int oy, int oz, int[] flat) {
        VoxelShape shape = Shapes.box(0, 0, 0, 1, 1, 1);
        for (int i = 0; i + 2 < flat.length; i += 3) {
            double dx = flat[i] - ox;
            double dy = flat[i + 1] - oy;
            double dz = flat[i + 2] - oz;
            shape = Shapes.or(shape, Shapes.box(dx, dy, dz, dx + 1, dy + 1, dz + 1));
        }
        return shape.optimize();
    }

    public static ItemStack resolve(String id) {
        try {
            int colon = id.indexOf(':');
            Identifier identifier = colon < 0 ? Identifier.withDefaultNamespace(id)
                    : Identifier.fromNamespaceAndPath(id.substring(0, colon), id.substring(colon + 1));
            return BuiltInRegistries.ITEM.getOptional(identifier).map(Item::getDefaultInstance).orElse(ItemStack.EMPTY);
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    public static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }
}
