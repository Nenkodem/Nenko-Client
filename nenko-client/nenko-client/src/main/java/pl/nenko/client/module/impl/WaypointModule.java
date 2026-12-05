package pl.nenko.client.module.impl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.phys.Vec3;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.gui.WaypointScreen;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.NumberSetting;
import pl.nenko.client.module.Waypoint;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Waypointy: znaczniki w swiecie z ikona (kolor albo dowolny przedmiot), nazwa i odlegloscia
 * (m, a od 1000 m w km). Klik w kafelek albo bind otwiera duze menu waypointow (WaypointScreen).
 * Gdy funkcja jest wylaczona, waypointy sa ukryte, a bindy nic nie robia.
 * Ukrywanie przy zblizeniu ustawia sie osobno dla kazdego waypointu.
 * Waypointy zapisuja sie osobno dla kazdego swiata/serwera w config/nenkoclient-waypoints.json.
 */
public class WaypointModule extends Module {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static WaypointModule instance;

    private final List<Waypoint> all = new ArrayList<>();
    /** Globalne ukrycie wszystkich waypointow (przycisk w menu waypointow); zapisywane w pliku waypointow. */
    private boolean hidden;
    private final BoolSetting deathWaypoints;
    private final NumberSetting deathRemoveDistance;
    private boolean deathHandled;

    public WaypointModule() {
        super("waypoints", "Waypoints", false);
        instance = this;
        addSetting(new KeySetting("key", "Waypoint menu key", () -> NenkoClient.WAYPOINT_KEY));
        addSetting(new KeySetting("addkey", "Add waypoint key", () -> NenkoClient.WAYPOINT_ADD_KEY));
        deathWaypoints = addSetting(new BoolSetting("death", "Death waypoints", true));
        deathRemoveDistance = addSetting(new NumberSetting("deathdist", "Remove death waypoint within (m)", 1, 50, 5));
        load();
    }

    public static WaypointModule get() {
        return instance;
    }

    /** Czy funkcja dziala (wlaczona) - tylko wtedy bind otwiera menu i widac waypointy. */
    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    // ---------- dane ----------

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nenkoclient-waypoints.json");
    }

    private void load() {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        try (Reader reader = Files.newBufferedReader(path)) {
            JsonElement root = JsonParser.parseReader(reader);
            JsonElement list = root;
            if (root != null && root.isJsonObject()) {
                JsonObject object = root.getAsJsonObject();
                hidden = object.has("hidden") && object.get("hidden").getAsBoolean();
                list = object.get("waypoints");
            }
            Waypoint[] loaded = list == null || !list.isJsonArray() ? null : GSON.fromJson(list, Waypoint[].class);
            if (loaded != null) {
                for (Waypoint waypoint : loaded) {
                    if (waypoint != null) {
                        all.add(waypoint);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie wczytac waypointow", e);
        }
    }

    public void save() {
        try (Writer writer = Files.newBufferedWriter(file())) {
            JsonObject root = new JsonObject();
            root.addProperty("hidden", hidden);
            root.add("waypoints", GSON.toJsonTree(all.toArray(new Waypoint[0])));
            GSON.toJson(root, writer);
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac waypointow", e);
        }
    }

    /** Klucz aktualnego swiata: adres serwera albo nazwa zapisu singleplayer. */
    public static String worldKey() {
        if (mc.getCurrentServer() != null) {
            return mc.getCurrentServer().ip;
        }
        if (mc.getSingleplayerServer() != null) {
            return "sp:" + mc.getSingleplayerServer().getWorldData().getLevelName();
        }
        return "unknown";
    }

    /** Id aktualnego wymiaru, np. minecraft:overworld. */
    public static String dimension() {
        if (mc.level == null) {
            return "minecraft:overworld";
        }
        // ResourceKey.toString() ma postac "ResourceKey[minecraft:dimension / minecraft:overworld]"
        String text = mc.level.dimension().toString();
        int slash = text.lastIndexOf('/');
        return text.substring(slash + 1).replace("]", "").trim();
    }

    /** Waypointy aktualnego swiata (wszystkie wymiary). */
    public List<Waypoint> forWorld() {
        String key = worldKey();
        List<Waypoint> result = new ArrayList<>();
        for (Waypoint waypoint : all) {
            if (key.equals(waypoint.world)) {
                result.add(waypoint);
            }
        }
        return result;
    }

    /** Dodaje waypoint w miejscu gracza (albo w 0,64,0, gdy nie ma gracza) i zwraca go. */
    public Waypoint addHere() {
        Waypoint waypoint = new Waypoint();
        waypoint.world = worldKey();
        waypoint.dimension = dimension();
        waypoint.name = "Waypoint " + (forWorld().size() + 1);
        if (mc.player != null) {
            waypoint.x = mc.player.getBlockX();
            waypoint.y = mc.player.getBlockY();
            waypoint.z = mc.player.getBlockZ();
        }
        all.add(waypoint);
        save();
        return waypoint;
    }

    @Override
    public void onTick() {
        if (mc.player == null || mc.level == null) {
            return;
        }
        if (mc.player.isDeadOrDying()) {
            // jeden waypoint na smierc, w miejscu, gdzie gracz zginal
            if (!deathHandled && deathWaypoints.get()) {
                Waypoint waypoint = new Waypoint();
                waypoint.world = worldKey();
                waypoint.dimension = dimension();
                waypoint.name = "Death";
                waypoint.x = mc.player.getBlockX();
                waypoint.y = mc.player.getBlockY();
                waypoint.z = mc.player.getBlockZ();
                waypoint.icon = "minecraft:skeleton_skull";
                waypoint.color = 0xFFFF5555;
                waypoint.death = true;
                all.add(waypoint);
                save();
            }
            deathHandled = true;
            return;
        }
        deathHandled = false;

        // waypoint smierci znika, gdy gracz do niego podejdzie
        String world = worldKey();
        String dimension = dimension();
        double limit = deathRemoveDistance.get();
        boolean removed = false;
        for (Waypoint waypoint : new ArrayList<>(all)) {
            if (!waypoint.death || !world.equals(waypoint.world) || !dimension.equals(waypoint.dimension)) {
                continue;
            }
            double dx = waypoint.x + 0.5 - mc.player.getX();
            double dy = waypoint.y + 0.5 - mc.player.getY();
            double dz = waypoint.z + 0.5 - mc.player.getZ();
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) < limit) {
                all.remove(waypoint);
                removed = true;
            }
        }
        if (removed) {
            save();
        }
    }

    /** Bind: tworzy waypoint w miejscu gracza bez otwierania menu i pokazuje krotki komunikat. */
    public void quickAdd() {
        Waypoint waypoint = addHere();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("Waypoint added: " + waypoint.name), true);
        }
    }

    public boolean isHidden() {
        return hidden;
    }

    public void toggleHidden() {
        hidden = !hidden;
        save();
    }

    public void remove(Waypoint waypoint) {
        all.remove(waypoint);
        save();
    }

    public static String formatDistance(double meters) {
        if (meters < 1000) {
            return (int) meters + "m";
        }
        return String.format(Locale.ROOT, "%.1fkm", meters / 1000.0);
    }

    // ---------- rysowanie w swiecie ----------

    /** Rysuje waypointy na ekranie: rzutuje ich pozycje z swiata na ekran na podstawie kamery gracza. */
    public void renderWorld(GuiGraphics graphics) {
        if (!isEnabled() || hidden || mc.player == null || mc.level == null) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 eye = mc.player.getEyePosition(partial);
        double yaw = Math.toRadians(mc.player.getViewYRot(partial));
        double pitch = Math.toRadians(mc.player.getViewXRot(partial));
        // wektory kamery: do przodu, w prawo i w gore
        double fx = -Math.sin(yaw) * Math.cos(pitch);
        double fy = -Math.sin(pitch);
        double fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw);
        double rz = -Math.sin(yaw);
        double ux = -rz * fy;
        double uy = rz * fx - rx * fz;
        double uz = rx * fy;

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        double tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        double aspect = width / (double) height;
        String world = worldKey();
        String dimension = dimension();

        for (Waypoint waypoint : all) {
            if (!waypoint.visible || !world.equals(waypoint.world) || !dimension.equals(waypoint.dimension)) {
                continue;
            }
            double dx = waypoint.x + 0.5 - eye.x;
            double dy = waypoint.y + 0.5 - eye.y;
            double dz = waypoint.z + 0.5 - eye.z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (waypoint.hideNear && distance < waypoint.nearDistance) {
                continue;
            }
            double depth = dx * fx + dy * fy + dz * fz;
            if (depth < 0.1) {
                continue; // za plecami
            }
            double side = dx * rx + dz * rz;
            double up = dx * ux + dy * uy + dz * uz;
            int sx = (int) Math.round(width / 2.0 + side / (depth * tanHalf * aspect) * (width / 2.0));
            int sy = (int) Math.round(height / 2.0 - up / (depth * tanHalf) * (height / 2.0));
            if (sx < 0 || sx > width || sy < 0 || sy > height) {
                continue;
            }
            drawMarker(graphics, waypoint, sx, sy, distance);
        }
    }

    private void drawMarker(GuiGraphics graphics, Waypoint waypoint, int sx, int sy, double distance) {
        int color = waypoint.color | 0xFF000000;
        if (waypoint.stack().isEmpty()) {
            // zwykly znacznik: kolorowa kropka z biala obwodka
            graphics.fill(sx - 4, sy - 4, sx + 4, sy + 4, 0xFFFFFFFF);
            graphics.fill(sx - 3, sy - 3, sx + 3, sy + 3, color);
        } else {
            graphics.renderItem(waypoint.stack(), sx - 8, sy - 8);
        }
        String name = waypoint.name;
        graphics.drawString(mc.font, name, sx - mc.font.width(name) / 2, sy - 22, color, true);
        String dist = formatDistance(distance);
        graphics.drawString(mc.font, dist, sx - mc.font.width(dist) / 2, sy + 10, 0xFFFFFFFF, true);
    }
}
