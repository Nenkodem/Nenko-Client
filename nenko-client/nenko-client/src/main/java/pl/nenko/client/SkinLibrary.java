package pl.nenko.client;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import pl.nenko.client.gui.ChatImages;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Skiny gracza z folderu nenko-skins i zmiana skina konta przez oficjalne API Mojang.
 * Token sesji idzie tylko do api.minecraftservices.com i nigdzie nie jest zapisywany ani logowany.
 */
public final class SkinLibrary {
    private static final URI UPLOAD = URI.create("https://api.minecraftservices.com/minecraft/profile/skins");
    private static final String PROFILE = "https://sessionserver.mojang.com/session/minecraft/profile/";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    /** Skin z pliku; texture ma zawsze uklad 64x64. */
    public record Skin(Path file, Identifier texture, boolean slim) {
    }

    private static final Map<String, Skin> LOADED = new HashMap<>();
    private static int nextId;

    /** Komunikat o ostatniej zmianie (angielski klucz do Lang) albo null. */
    public static volatile String status;
    public static volatile boolean busy;
    /** Skin ustawiony w tej sesji: od razu widoczny u siebie w grze, bez restartu. */
    public static volatile Identifier changedSkin;
    public static volatile boolean changedSlim;

    private SkinLibrary() {
    }

    public static Path folder() {
        Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("nenko-skins");
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nenko: nie mozna utworzyc folderu skinow", e);
        }
        return dir;
    }

    /** Poprawne skiny z folderu, alfabetycznie. Wolac z watku gry. */
    public static List<Skin> list() {
        List<Skin> out = new ArrayList<>();
        try (Stream<Path> files = Files.list(folder())) {
            for (Path file : files.filter(SkinLibrary::isPng).sorted().toList()) {
                Skin skin = load(file);
                if (skin != null) {
                    out.add(skin);
                }
            }
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nenko: nie mozna odczytac folderu skinow", e);
        }
        return out;
    }

    private static boolean isPng(Path file) {
        return file.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".png");
    }

    private static BufferedImage read(Path file) throws IOException {
        if (Files.size(file) > 100_000) {
            return null;
        }
        BufferedImage img = ImageIO.read(file.toFile());
        if (img == null || img.getWidth() != 64 || (img.getHeight() != 64 && img.getHeight() != 32)) {
            return null;
        }
        return img;
    }

    private static Skin load(Path file) {
        try {
            String key = file + ":" + Files.getLastModifiedTime(file).toMillis();
            if (LOADED.containsKey(key)) {
                return LOADED.get(key);
            }
            Skin skin = null;
            BufferedImage img = read(file);
            if (img != null) {
                BufferedImage full = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = full.createGraphics();
                g.drawImage(img, 0, 0, null);
                if (img.getHeight() == 32) {
                    // stary uklad: lewa noga i reka jak prawe
                    g.drawImage(img.getSubimage(0, 16, 16, 16), 16, 48, null);
                    g.drawImage(img.getSubimage(40, 16, 16, 16), 32, 48, null);
                }
                g.dispose();
                // cienkie rece: czwarta kolumna pikseli tylu reki jest przezroczysta
                boolean slim = img.getHeight() == 64 && (full.getRGB(54, 20) >>> 24) == 0;
                ByteArrayOutputStream png = new ByteArrayOutputStream();
                ImageIO.write(full, "png", png);
                NativeImage image = NativeImage.read(new ByteArrayInputStream(png.toByteArray()));
                skin = new Skin(file, ChatImages.register("skin" + nextId++, image).id(), slim);
            }
            LOADED.put(key, skin);
            return skin;
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko: nie mozna wczytac skina {}", file.getFileName(), e);
            return null;
        }
    }

    /** Kopiuje przeciagniete pliki do folderu; zwraca false, gdy zaden nie byl skinem. */
    public static boolean add(List<Path> files) {
        boolean added = false;
        for (Path file : files) {
            try {
                if (isPng(file) && read(file) != null) {
                    Files.copy(file, folder().resolve(file.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
                    added = true;
                }
            } catch (IOException e) {
                NenkoClient.LOGGER.warn("Nenko: nie mozna dodac skina {}", file.getFileName(), e);
            }
        }
        return added;
    }

    private static volatile boolean savedCurrent;

    /** Dopisuje do folderu skin, ktory konto ma teraz (publiczny profil Mojang, bez tokenu), jesli go tam nie ma. */
    public static void saveCurrent() {
        if (savedCurrent) {
            return;
        }
        savedCurrent = true;
        String id = Minecraft.getInstance().getUser().getProfileId().toString().replace("-", "");
        Path dir = folder();
        Thread thread = new Thread(() -> {
            try {
                HttpResponse<String> profile = HTTP.send(HttpRequest.newBuilder(URI.create(PROFILE + id))
                        .timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString());
                if (profile.statusCode() != 200) {
                    // konto offline nie ma profilu; inne bledy sprobujemy przy nastepnym otwarciu
                    savedCurrent = profile.statusCode() == 204 || profile.statusCode() == 404;
                    return;
                }
                String url = skinUrl(profile.body());
                if (url == null) {
                    return;
                }
                HttpResponse<byte[]> png = HTTP.send(HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofByteArray());
                BufferedImage current = png.statusCode() == 200
                        ? ImageIO.read(new ByteArrayInputStream(png.body())) : null;
                if (current == null) {
                    savedCurrent = false;
                    return;
                }
                try (Stream<Path> files = Files.list(dir)) {
                    for (Path file : files.filter(SkinLibrary::isPng).toList()) {
                        if (same(current, read(file))) {
                            return;
                        }
                    }
                }
                String name = url.substring(url.lastIndexOf('/') + 1);
                Path tmp = dir.resolve("skin.tmp");
                Files.write(tmp, png.body());
                Files.move(tmp, dir.resolve("skin-" + name.substring(0, Math.min(8, name.length())) + ".png"),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (Exception e) {
                savedCurrent = false;
                NenkoClient.LOGGER.warn("Nenko: nie udalo sie zapisac obecnego skina", e);
            }
        }, "nenko-skin-save");
        thread.setDaemon(true);
        thread.start();
    }

    /** Adres skina z odpowiedzi profilu (tylko serwer tekstur Minecrafta). */
    private static String skinUrl(String profile) {
        for (var property : JsonParser.parseString(profile).getAsJsonObject().getAsJsonArray("properties")) {
            var p = property.getAsJsonObject();
            if (!"textures".equals(p.get("name").getAsString())) {
                continue;
            }
            String json = new String(Base64.getDecoder().decode(p.get("value").getAsString()), StandardCharsets.UTF_8);
            var textures = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
            if (textures.has("SKIN")) {
                String url = textures.getAsJsonObject("SKIN").get("url").getAsString()
                        .replaceFirst("^http://", "https://");
                return url.startsWith("https://textures.minecraft.net/") ? url : null;
            }
        }
        return null;
    }

    private static boolean same(BufferedImage a, BufferedImage b) {
        if (b == null || a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) {
            return false;
        }
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                int p = a.getRGB(x, y);
                int q = b.getRGB(x, y);
                // kolor przezroczystych pikseli nie ma znaczenia
                if (p != q && ((p >>> 24) != 0 || (q >>> 24) != 0)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Ustawia skin na koncie; onSuccess wola sie na watku gry. */
    public static void upload(Skin skin, boolean slim) {
        if (busy) {
            return;
        }
        busy = true;
        status = "Uploading...";
        Minecraft mc = Minecraft.getInstance();
        try {
            String boundary = "nenko" + System.nanoTime();
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            body.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n"
                    + (slim ? "slim" : "classic") + "\r\n--" + boundary
                    + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\n"
                    + "Content-Type: image/png\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            body.write(Files.readAllBytes(skin.file()));
            body.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder(UPLOAD)
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + mc.getUser().getAccessToken())
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                    .build();
            HTTP.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, error) -> {
                busy = false;
                if (error == null && response.statusCode() / 100 == 2) {
                    status = "Skin changed. Others see it after you rejoin.";
                    mc.execute(() -> {
                        changedSlim = slim;
                        changedSkin = skin.texture();
                    });
                } else if (error == null && response.statusCode() == 429) {
                    status = "Too many changes, wait a moment";
                } else {
                    status = "Could not change the skin";
                }
            });
        } catch (Exception e) {
            busy = false;
            status = "Could not change the skin";
        }
    }
}
