package pl.nenko.client;

import pl.nenko.client.module.Waypoint;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Import waypointow z Xaero's Minimap / World Map. Czyta pliki xaero/minimap/&lt;swiat&gt;/dim%&lt;wymiar&gt;/mw$*.txt,
 * wiersze "waypoint:nazwa:symbol:x:y:z:kolor:wylaczony:typ:zestaw:...".
 */
public final class XaeroImport {
    /** Kolory Xaero (indeksy 0-15) = kolory czatu Minecrafta. */
    private static final int[] COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private XaeroImport() {
    }

    /** Folder z danymi minimapy Xaero. */
    public static Path root() {
        return net.minecraft.client.Minecraft.getInstance().gameDirectory.toPath().resolve("xaero").resolve("minimap");
    }

    /** Foldery swiatow Xaero (serwery i zapisy singleplayer). */
    public static List<Path> worlds() {
        List<Path> result = new ArrayList<>();
        Path root = root();
        if (!Files.isDirectory(root)) {
            return result;
        }
        try (Stream<Path> stream = Files.list(root)) {
            stream.filter(Files::isDirectory).sorted().forEach(result::add);
        } catch (IOException ignored) {
            // brak
        }
        return result;
    }

    /**
     * Klucz swiata w naszych waypointach dla folderu Xaero: Multiplayer_adres[_port] -> adres serwera,
     * Singleplayer_nazwa -> sp:nazwa; inne foldery wchodza pod swoja nazwa.
     */
    public static String worldKey(Path world) {
        String name = world.getFileName().toString();
        if (name.startsWith("Multiplayer_")) {
            String rest = name.substring("Multiplayer_".length());
            int us = rest.lastIndexOf('_');
            if (us > 0 && rest.substring(us + 1).matches("\\d{1,5}")) {
                String port = rest.substring(us + 1);
                rest = port.equals("25565") ? rest.substring(0, us) : rest.substring(0, us) + ":" + port;
            }
            return rest;
        }
        if (name.startsWith("Singleplayer_")) {
            return "sp:" + name.substring("Singleplayer_".length());
        }
        return name;
    }

    /** Importuje waypointy ze wszystkich swiatow Xaero naraz, kazdy do odpowiadajacego mu serwera/zapisu. */
    public static void importAll() {
        var module = pl.nenko.client.module.impl.WaypointModule.get();
        List<Path> worlds = worlds();
        int added = 0;
        int total = 0;
        int used = 0;
        for (Path world : worlds) {
            List<Waypoint> list = read(world);
            if (list.isEmpty()) {
                continue;
            }
            used++;
            total += list.size();
            added += module.importWaypoints(list, worldKey(world));
        }
        Toasts.push(worlds.isEmpty() ? Lang.t("No Xaero's Minimap waypoints found")
                : (Lang.current() == Lang.Language.PL ? "Zaimportowano " + added + " z " + total + " punktów z " + used + " światów" : "Imported " + added + " of " + total + " waypoints from " + used + " worlds"));
    }

    /** Wszystkie waypointy z folderu swiata Xaero (wszystkie wymiary i zestawy). */
    public static List<Waypoint> read(Path world) {
        List<Waypoint> result = new ArrayList<>();
        try (Stream<Path> dims = Files.list(world)) {
            for (Path dir : (Iterable<Path>) dims.filter(Files::isDirectory).sorted()::iterator) {
                String dimension = dimension(dir.getFileName().toString());
                if (dimension == null) {
                    continue;
                }
                try (Stream<Path> files = Files.list(dir)) {
                    for (Path file : (Iterable<Path>) files.filter(f -> {
                        String n = f.getFileName().toString();
                        return n.startsWith("mw$") && n.endsWith(".txt");
                    }).sorted()::iterator) {
                        parse(file, dimension, result);
                    }
                }
            }
        } catch (IOException ignored) {
            // brak
        }
        return result;
    }

    private static String dimension(String folder) {
        if (!folder.startsWith("dim%")) {
            return null;
        }
        String id = folder.substring(4);
        return switch (id) {
            case "0" -> "minecraft:overworld";
            case "-1" -> "minecraft:the_nether";
            case "1" -> "minecraft:the_end";
            default -> id.contains("$") ? id.replace('$', ':') : "minecraft:" + id;
        };
    }

    private static int number(String text, int fallback) {
        try {
            return (int) Math.floor(Double.parseDouble(text.trim()));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void parse(Path file, String dimension, List<Waypoint> out) throws IOException {
        for (String line : Files.readAllLines(file)) {
            if (!line.startsWith("waypoint:")) {
                continue;
            }
            String[] p = line.split(":", -1);
            if (p.length < 8) {
                continue;
            }
            Waypoint w = new Waypoint();
            w.dimension = dimension;
            w.name = p[1].replace("§§", ":");
            w.x = number(p[3], 0);
            w.y = number(p[4], 64);
            w.z = number(p[5], 0);
            int color = Math.floorMod(number(p[6], 10), COLORS.length);
            w.color = 0xFF000000 | COLORS[color];
            w.visible = !"true".equalsIgnoreCase(p[7]);
            out.add(w);
        }
    }
}
