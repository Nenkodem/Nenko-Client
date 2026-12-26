package pl.nenko.client.module.impl;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.gui.WaypointScreen;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.KeySetting;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.NumberSetting;
import pl.nenko.client.module.Setting;
import pl.nenko.client.module.Waypoint;
import pl.nenko.client.module.WaypointStyle;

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
    private final BoolSetting highlight;
    /** Style wygladu waypointow: indeks 0 to wbudowany "Nenko"; domyslny styl dla nowych waypointow. */
    private final List<WaypointStyle> styles = new ArrayList<>();
    private WaypointStyle defaultStyle;
    private final BoolSetting distScale;
    private final NumberSetting farMin;

    /** Przytrzymanie bindu dluzej niz tyle ticków wlacza zaznaczanie blokow. */
    private static final int HOLD_TICKS = 8;
    private static final int MAX_BLOCKS = 64;
    private int heldTicks;
    private boolean selecting;
    private final List<int[]> selection = new ArrayList<>();

    public WaypointModule() {
        super("waypoints", "Waypoints", false);
        instance = this;
        addSetting(new KeySetting("key", "Waypoint menu key", () -> NenkoClient.WAYPOINT_KEY));
        addSetting(new KeySetting("addkey", "Add waypoint key", () -> NenkoClient.WAYPOINT_ADD_KEY));
        Setting importer = addSetting(new pl.nenko.client.module.ActionSetting("import", "Import waypoints", "Import",
                () -> pl.nenko.client.XaeroImport.importAll()));
        importer.setCategory("Import");
        deathWaypoints = addSetting(new BoolSetting("death", "Death waypoints", true));
        deathWaypoints.setCategory("Death");
        highlight = addSetting(new BoolSetting("highlight", "Highlight blocks", true));
        styles.add(WaypointStyle.builtIn());
        defaultStyle = styles.get(0);
        distScale = addSetting(new BoolSetting("distscale", "Smaller when far", true));
        distScale.setCategory("Distance");
        farMin = addSetting(new NumberSetting("farmin", "Min size when far (%)", 10, 100, 40));
        farMin.setCategory("Distance");
        farMin.setVisibleWhen(distScale::get);
        deathRemoveDistance = addSetting(new NumberSetting("deathdist", "Remove within (m)", 1, 50, 5));
        deathRemoveDistance.setCategory("Death");
        deathRemoveDistance.setVisibleWhen(deathWaypoints::get);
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
                JsonElement savedStyles = object.get("styles");
                if (savedStyles != null && savedStyles.isJsonArray()) {
                    WaypointStyle[] custom = GSON.fromJson(savedStyles, WaypointStyle[].class);
                    if (custom != null) {
                        for (WaypointStyle style : custom) {
                            if (style != null) {
                                styles.add(style);
                            }
                        }
                    }
                }
                if (object.has("defaultStyle")) {
                    String wanted = object.get("defaultStyle").getAsString();
                    for (WaypointStyle style : styles) {
                        if (style.name.equals(wanted)) {
                            defaultStyle = style;
                            break;
                        }
                    }
                }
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
            root.add("styles", GSON.toJsonTree(styles.subList(1, styles.size()).toArray(new WaypointStyle[0])));
            root.addProperty("defaultStyle", defaultStyle.name);
            GSON.toJson(root, writer);
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac waypointow", e);
        }
    }

    private static Object keyServer;
    private static String localKey;
    private static Object dimensionKey;
    private static String dimensionName;

    /** Klucz aktualnego swiata: adres serwera albo nazwa zapisu singleplayer. */
    public static String worldKey() {
        if (mc.getCurrentServer() != null) {
            return mc.getCurrentServer().ip;
        }
        var local = mc.getSingleplayerServer();
        if (local != null) {
            if (local != keyServer) {
                keyServer = local;
                localKey = "sp:" + local.getWorldData().getLevelName();
            }
            return localKey;
        }
        return "unknown";
    }

    /** Id aktualnego wymiaru, np. minecraft:overworld. */
    public static String dimension() {
        if (mc.level == null) {
            return "minecraft:overworld";
        }
        // ResourceKey.toString() ma postac "ResourceKey[minecraft:dimension / minecraft:overworld]"
        if (mc.level.dimension() != dimensionKey) {
            dimensionKey = mc.level.dimension();
            String text = dimensionKey.toString();
            int slash = text.lastIndexOf('/');
            dimensionName = text.substring(slash + 1).replace("]", "").trim();
        }
        return dimensionName;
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

    // ---------- style ----------

    public List<WaypointStyle> styles() {
        return styles;
    }

    public boolean isBuiltIn(WaypointStyle style) {
        return style == styles.get(0);
    }

    public WaypointStyle defaultStyle() {
        return defaultStyle;
    }

    public void setDefaultStyle(WaypointStyle style) {
        defaultStyle = style;
        save();
    }

    /** Dodaje nowy styl (kopia wygladu podanego stylu) o wolnej nazwie "Style N". */
    public WaypointStyle addStyle(WaypointStyle base) {
        int n = styles.size();
        String name;
        boolean taken;
        do {
            name = "Style " + n++;
            taken = false;
            for (WaypointStyle style : styles) {
                if (style.name.equals(name)) {
                    taken = true;
                }
            }
        } while (taken);
        WaypointStyle created = base.copy(name);
        styles.add(created);
        save();
        return created;
    }

    public void removeStyle(WaypointStyle style) {
        if (isBuiltIn(style)) {
            return;
        }
        styles.remove(style);
        if (defaultStyle == style) {
            defaultStyle = styles.get(0);
        }
        save();
    }

    /** Nowy waypoint z domyslnymi ustawieniami z menu funkcji (nazwa, rozmiar ikony). */
    private Waypoint newWaypoint() {
        Waypoint waypoint = new Waypoint();
        defaultStyle.applyTo(waypoint);
        return waypoint;
    }

    /**
     * Dodaje zaimportowane waypointy do aktualnego swiata (pomija te, ktore juz sa: ta sama nazwa, wymiar i pozycja).
     * Zwraca liczbe dodanych.
     */
    public int importWaypoints(List<Waypoint> imported) {
        return importWaypoints(imported, worldKey());
    }

    /** Jak wyzej, ale do swiata o podanym kluczu (adres serwera albo sp:nazwa). */
    public int importWaypoints(List<Waypoint> imported, String key) {
        int added = 0;
        for (Waypoint in : imported) {
            boolean exists = false;
            for (Waypoint w : all) {
                if (key.equals(w.world) && w.dimension.equals(in.dimension) && w.x == in.x && w.y == in.y
                        && w.z == in.z && w.name.equals(in.name)) {
                    exists = true;
                    break;
                }
            }
            if (exists) {
                continue;
            }
            Waypoint waypoint = newWaypoint();
            waypoint.world = key;
            waypoint.dimension = in.dimension;
            waypoint.name = in.name;
            waypoint.x = in.x;
            waypoint.y = in.y;
            waypoint.z = in.z;
            waypoint.color = in.color;
            waypoint.visible = in.visible;
            all.add(waypoint);
            added++;
        }
        if (added > 0) {
            save();
        }
        return added;
    }

    /** Dodaje waypoint w miejscu gracza (albo w 0,64,0, gdy nie ma gracza) i zwraca go. */
    public Waypoint addHere() {
        Waypoint waypoint = newWaypoint();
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
                Waypoint waypoint = newWaypoint();
                waypoint.world = worldKey();
                waypoint.dimension = dimension();
                waypoint.name = "Death";
                waypoint.x = mc.player.getBlockX();
                waypoint.y = mc.player.getBlockY();
                waypoint.z = mc.player.getBlockZ();
                waypoint.icon = "nenko:skull";
                waypoint.color = 0xFFFF5555;
                waypoint.death = true;
                all.add(waypoint);
                save();
            }
            deathHandled = true;
            return;
        }
        deathHandled = false;
        tickAddKey();

        // waypoint smierci znika, gdy gracz do niego podejdzie
        String world = worldKey();
        String dimension = dimension();
        double limit = deathRemoveDistance.get();
        boolean removed = false;
        for (Waypoint waypoint : new ArrayList<>(all)) {
            if (!waypoint.death || waypoint.locked || !world.equals(waypoint.world) || !dimension.equals(waypoint.dimension)) {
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

    /** Bind dodawania: krotkie klikniecie = waypoint na pozycji gracza, przytrzymanie = zaznaczanie blokow, na ktore patrzysz. */
    private void tickAddKey() {
        if (NenkoClient.WAYPOINT_ADD_KEY == null) {
            return;
        }
        boolean clicked = false;
        while (NenkoClient.WAYPOINT_ADD_KEY.consumeClick()) {
            clicked = true;
        }
        if (mc.screen != null) {
            resetSelection();
            return;
        }
        if (NenkoClient.WAYPOINT_ADD_KEY.isDown()) {
            heldTicks++;
            if (heldTicks >= HOLD_TICKS) {
                selecting = true;
                if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                    BlockPos pos = hit.getBlockPos();
                    boolean known = false;
                    for (int[] block : selection) {
                        if (block[0] == pos.getX() && block[1] == pos.getY() && block[2] == pos.getZ()) {
                            known = true;
                            break;
                        }
                    }
                    if (!known && selection.size() < MAX_BLOCKS) {
                        selection.add(new int[]{pos.getX(), pos.getY(), pos.getZ()});
                    }
                }
                mc.player.displayClientMessage(Component.literal("Selected blocks: " + selection.size()
                        + " (release to create)"), true);
            }
            return;
        }
        if (selecting && !selection.isEmpty()) {
            createFromSelection();
        } else if (heldTicks > 0 || clicked) {
            quickAdd();
        }
        resetSelection();
    }

    private void resetSelection() {
        heldTicks = 0;
        selecting = false;
        selection.clear();
    }

    private void createFromSelection() {
        Waypoint waypoint = newWaypoint();
        waypoint.world = worldKey();
        waypoint.dimension = dimension();
        waypoint.name = "Waypoint " + (forWorld().size() + 1);
        int[] first = selection.get(0);
        waypoint.x = first[0];
        waypoint.y = first[1];
        waypoint.z = first[2];
        waypoint.blocks = new int[(selection.size() - 1) * 3];
        for (int i = 1; i < selection.size(); i++) {
            System.arraycopy(selection.get(i), 0, waypoint.blocks, (i - 1) * 3, 3);
        }
        all.add(waypoint);
        save();
        mc.player.displayClientMessage(Component.literal("Waypoint added: " + waypoint.name + " ("
                + selection.size() + " blocks)"), true);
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

    /** Usuwa wszystkie waypointy tego swiata oprocz zablokowanych; zwraca liczbe usunietych. */
    public int removeUnlocked() {
        String key = worldKey();
        int before = all.size();
        all.removeIf(waypoint -> key.equals(waypoint.world) && !waypoint.locked);
        save();
        return before - all.size();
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

    private static final double HIGHLIGHT_RANGE = 256;
    private static final float LINE_WIDTH = 3.0f;

    // kamera z biezacej klatki (do rzutowania znacznikow na ekran)
    private double ex;
    private double ey;
    private double ez;
    private double fx;
    private double fy;
    private double fz;
    private double rx;
    private double rz;
    private double ux;
    private double uy;
    private double uz;
    private int width;
    private int height;
    private double tanHalf;
    private double aspect;

    private VoxelShape previewShape;
    private int previewSize = -1;

    /**
     * Podswietlenie blokow w swiecie (prawdziwe renderowanie z testem glebi - nie swieci przez sciany).
     * Bloki jednego waypointu sa polaczone w jeden obrys. Wywolywane z eventu renderu swiata.
     */
    public void renderBlocks(PoseStack poseStack, MultiBufferSource consumers, Vec3 cam) {
        cameraPos = cam;
        if (!isEnabled() || mc.player == null || mc.level == null || consumers == null || cam == null) {
            return;
        }
        VertexConsumer lines = null;
        // podglad zaznaczanych blokow (trzymasz bind)
        if (!selection.isEmpty()) {
            if (previewShape == null || previewSize != selection.size()) {
                int[] first = selection.get(0);
                int[] rest = new int[(selection.size() - 1) * 3];
                for (int i = 1; i < selection.size(); i++) {
                    System.arraycopy(selection.get(i), 0, rest, (i - 1) * 3, 3);
                }
                previewShape = Waypoint.buildShape(first[0], first[1], first[2], rest);
                previewSize = selection.size();
            }
            int[] first = selection.get(0);
            lines = pl.nenko.client.Compat.lines(consumers);
            pl.nenko.client.Compat.renderShape(poseStack, lines, previewShape, first[0] - cam.x, first[1] - cam.y,
                    first[2] - cam.z, 0xFF2ECC71, LINE_WIDTH);
        } else {
            previewShape = null;
            previewSize = -1;
        }
        if (!hidden && highlight.get()) {
            String world = worldKey();
            String dimension = dimension();
            for (Waypoint waypoint : all) {
                if (!waypoint.visible || !world.equals(waypoint.world) || !dimension.equals(waypoint.dimension)) {
                    continue;
                }
                double dx = waypoint.x + 0.5 - cam.x;
                double dy = waypoint.y + 0.5 - cam.y;
                double dz = waypoint.z + 0.5 - cam.z;
                double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
                if (distance > HIGHLIGHT_RANGE || (waypoint.hideNear && distance < waypoint.nearDistance)) {
                    continue;
                }
                if (lines == null) {
                    lines = pl.nenko.client.Compat.lines(consumers);
                }
                pl.nenko.client.Compat.renderShape(poseStack, lines, waypoint.shape(), waypoint.x - cam.x, waypoint.y - cam.y,
                        waypoint.z - cam.z, waypoint.color | 0xFF000000, LINE_WIDTH);
            }
        }
        if (lines != null && consumers instanceof MultiBufferSource.BufferSource source) {
            pl.nenko.client.Compat.endLines(source);
        }
    }

    /** Pozycja kamery z ostatniej klatki swiata. */
    private Vec3 cameraPos;

    /** Rysuje waypointy na ekranie: rzutuje ich pozycje z swiata na ekran na podstawie kamery gracza. */
    public void renderWorld(GuiGraphics graphics) {
        if (!isEnabled() || mc.player == null || mc.level == null) {
            return;
        }
        if (hidden) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        net.minecraft.world.entity.Entity view = mc.getCameraEntity() != null ? mc.getCameraEntity() : mc.player;
        Vec3 eye = view.getEyePosition(partial);
        float viewYaw = view.getViewYRot(partial);
        float viewPitch = view.getViewXRot(partial);
        net.minecraft.client.CameraType type = mc.options.getCameraType();
        boolean freelook = FreelookModule.isActive();
        if (freelook) {
            // freelook obraca sama kamere, gracz patrzy gdzie indziej
            viewYaw = FreelookModule.getYaw();
            viewPitch = FreelookModule.getPitch();
        }
        if (!type.isFirstPerson()) {
            // kamera 3. osoby: z tylu (F5) patrzy tak jak gracz, z przodu (F5 x2) w druga strone
            if (type.isMirrored() && !freelook) {
                viewYaw += 180f;
                viewPitch = -viewPitch;
            }
            double yr = Math.toRadians(viewYaw);
            double pr = Math.toRadians(viewPitch);
            double dirX = -Math.sin(yr) * Math.cos(pr);
            double dirY = -Math.sin(pr);
            double dirZ = Math.cos(yr) * Math.cos(pr);
            eye = eye.add(-dirX * 4.0, -dirY * 4.0, -dirZ * 4.0);
        }
        // prawdziwa pozycja kamery z rysowania swiata (np. przysunieta przez sciane w 3. osobie)
        if (cameraPos != null) {
            eye = cameraPos;
        }
        ex = eye.x;
        ey = eye.y;
        ez = eye.z;
        double yaw = Math.toRadians(viewYaw);
        double pitch = Math.toRadians(viewPitch);
        // wektory kamery: do przodu, w prawo i w gore
        fx = -Math.sin(yaw) * Math.cos(pitch);
        fy = -Math.sin(pitch);
        fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw);
        rz = -Math.sin(yaw);
        ux = -rz * fy;
        uy = rz * fx - rx * fz;
        uz = rx * fy;

        width = graphics.guiWidth();
        height = graphics.guiHeight();
        tanHalf = Math.tan(Math.toRadians(mc.options.fov().get()) / 2.0);
        aspect = width / (double) height;

        String world = worldKey();
        String dimension = dimension();
        for (Waypoint waypoint : all) {
            if (!waypoint.visible || !world.equals(waypoint.world) || !dimension.equals(waypoint.dimension)) {
                continue;
            }
            double dx = waypoint.x + 0.5 - ex;
            double dy = waypoint.y + 0.5 - ey;
            double dz = waypoint.z + 0.5 - ez;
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
            drawMarker(graphics, waypoint, sx, sy, distance, distanceFactor(distance));
        }
    }

    /** Im dalej od waypointu, tym mniejszy znacznik (do minimum z ustawien). */
    private float distanceFactor(double distance) {
        if (!distScale.get()) {
            return 1f;
        }
        double t = Math.max(0, Math.min(1, (distance - 15) / (300 - 15)));
        float min = farMin.get() / 100f;
        return (float) (1 - t * (1 - min));
    }

    /** Pierwsza litera nazwy waypointu (ikona, gdy nie wybrano przedmiotu). */
    public static String letter(Waypoint waypoint) {
        String name = waypoint.name == null ? "" : waypoint.name.trim();
        if (name.isEmpty()) {
            return "?";
        }
        return new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.ROOT);
    }

    /** Podglad znacznika w kreatorze (bez zmniejszania z odleglosci). */
    public void drawPreview(GuiGraphics graphics, Waypoint waypoint, int sx, int sy) {
        drawMarker(graphics, waypoint, sx, sy, 50.0, 1f);
    }

    private void drawMarker(GuiGraphics graphics, Waypoint waypoint, int sx, int sy, double distance, float far) {
        int color = waypoint.color | 0xFF000000;
        float iconScale = far * Math.max(0.1f, waypoint.size / 100f);
        float textScale = far * Math.max(0.25f, waypoint.textSize / 100f);
        boolean plain = waypoint.stack().isEmpty() && !waypoint.isSkull();

        // ikona (skalowana wokol swojego srodka); bez przedmiotu to pierwsza litera nazwy
        if (waypoint.showIcon) {
            graphics.pose().pushMatrix();
            graphics.pose().translate((float) sx, (float) sy);
            graphics.pose().scale(iconScale, iconScale);
            if (plain) {
                graphics.pose().scale(2f, 2f);
                String letter = letter(waypoint);
                graphics.drawString(mc.font, letter, -mc.font.width(letter) / 2, -4, color, true);
            } else {
                if (waypoint.isSkull()) {
                    Waypoint.drawSkull(graphics, -8, -8);
                } else {
                    graphics.renderItem(waypoint.stack(), -8, -8);
                }
            }
            graphics.pose().popMatrix();
        }

        // nazwa nad ikona i odleglosc pod nia - skalowane odlegloscia i rozmiarem tekstu, nie rozmiarem ikony
        float half = textHalf(waypoint, iconScale);
        int offset = Math.round(half / textScale);
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) sx, (float) sy);
        graphics.pose().scale(textScale, textScale);
        if (waypoint.showName && !waypoint.death && !waypoint.name.isEmpty()) {
            graphics.drawString(mc.font, waypoint.name, -mc.font.width(waypoint.name) / 2, -offset - 12, color, true);
        }
        if (waypoint.showDistance) {
            String dist = formatDistance(distance);
            graphics.drawString(mc.font, dist, -mc.font.width(dist) / 2, offset + 3, 0xFFFFFFFF, true);
        }
        graphics.pose().popMatrix();
    }

    /** Odstep napisow od srodka znacznika (mniejszy, gdy ikony nie ma). */
    private static float textHalf(Waypoint waypoint, float iconScale) {
        return waypoint.showIcon ? 9 * iconScale : 3;
    }

    /** Czesci znacznika w kreatorze. */
    public static final int PART_ICON = 1;
    public static final int PART_NAME = 2;
    public static final int PART_DIST = 3;

    /** Prostokat {x, y, w, h} danej czesci podgladu (jak w drawPreview), do klikania i zmiany rozmiaru w kreatorze. */
    public int[] partBounds(Waypoint waypoint, int part, int sx, int sy) {
        float iconScale = Math.max(0.1f, waypoint.size / 100f);
        float textScale = Math.max(0.25f, waypoint.textSize / 100f);
        if (part == PART_ICON) {
            int s = Math.max(6, Math.round(16 * iconScale));
            return new int[]{sx - s / 2, sy - s / 2, s, s};
        }
        int offset = Math.round(textHalf(waypoint, iconScale) / textScale);
        String text = part == PART_NAME ? waypoint.name : formatDistance(50.0);
        int w = Math.max(8, Math.round(mc.font.width(text) * textScale));
        int h = Math.round(9 * textScale);
        int top = part == PART_NAME ? Math.round((-offset - 12) * textScale) : Math.round((offset + 3) * textScale);
        return new int[]{sx - w / 2, sy + top, w, h};
    }

    public static boolean partShown(Waypoint waypoint, int part) {
        return switch (part) {
            case PART_ICON -> waypoint.showIcon;
            case PART_NAME -> waypoint.showName && !waypoint.name.isEmpty();
            default -> waypoint.showDistance;
        };
    }

    public static void setPartShown(Waypoint waypoint, int part, boolean shown) {
        switch (part) {
            case PART_ICON -> waypoint.showIcon = shown;
            case PART_NAME -> waypoint.showName = shown;
            default -> waypoint.showDistance = shown;
        }
    }
}
