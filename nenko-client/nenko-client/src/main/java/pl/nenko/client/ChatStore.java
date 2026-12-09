package pl.nenko.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lokalna historia czatu: wiadomosci i obrazy zostaja na dysku gracza na stale,
 * nawet gdy serwer usunie je po kilku dniach. Folder: .minecraft/nenkoclient/chat/.
 */
public final class ChatStore {
    public record Entry(long id, boolean mine, String text, long image) {
    }

    private ChatStore() {
    }

    private static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("nenkoclient").resolve("chat");
    }

    private static Path file(String friendUuid) {
        return dir().resolve(friendUuid.replaceAll("[^0-9a-zA-Z-]", "") + ".json");
    }

    public static synchronized List<Entry> load(String friendUuid) {
        List<Entry> out = new ArrayList<>();
        try {
            Path f = file(friendUuid);
            if (Files.exists(f)) {
                JsonArray arr = JsonParser.parseString(Files.readString(f)).getAsJsonArray();
                for (JsonElement e : arr) {
                    JsonObject o = e.getAsJsonObject();
                    out.add(new Entry(o.get("id").getAsLong(), o.get("mine").getAsBoolean(),
                            o.get("text").getAsString(), o.has("image") ? o.get("image").getAsLong() : 0));
                }
            }
        } catch (Exception ex) {
            NenkoClient.LOGGER.warn("Nenko: nie mozna wczytac historii czatu", ex);
        }
        return out;
    }

    public static synchronized void save(String friendUuid, List<Entry> entries) {
        try {
            Files.createDirectories(dir());
            JsonArray arr = new JsonArray();
            for (Entry e : entries) {
                JsonObject o = new JsonObject();
                o.addProperty("id", e.id());
                o.addProperty("mine", e.mine());
                o.addProperty("text", e.text());
                if (e.image() != 0) {
                    o.addProperty("image", e.image());
                }
                arr.add(o);
            }
            Files.writeString(file(friendUuid), arr.toString());
        } catch (Exception ex) {
            NenkoClient.LOGGER.warn("Nenko: nie mozna zapisac historii czatu", ex);
        }
    }

    // ---------- obrazy ----------

    private static Path imageFile(long id) {
        return dir().resolve("images").resolve(id + ".img");
    }

    public static byte[] loadImage(long id) {
        try {
            Path f = imageFile(id);
            return Files.exists(f) ? Files.readAllBytes(f) : null;
        } catch (Exception e) {
            return null;
        }
    }

    public static void saveImage(long id, byte[] bytes) {
        try {
            Path f = imageFile(id);
            Files.createDirectories(f.getParent());
            Files.write(f, bytes);
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko: nie mozna zapisac obrazu z czatu", e);
        }
    }
}
