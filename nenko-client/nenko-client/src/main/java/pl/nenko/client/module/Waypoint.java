package pl.nenko.client.module;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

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
    public boolean hideNear = false;
    public int nearDistance = 10;

    private transient String cachedFor;
    private transient ItemStack cachedStack = ItemStack.EMPTY;

    public Waypoint() {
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
