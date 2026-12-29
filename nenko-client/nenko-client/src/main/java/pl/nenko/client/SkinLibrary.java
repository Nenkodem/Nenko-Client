package pl.nenko.client;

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
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

    /** Skin z pliku; texture ma zawsze uklad 64x64. */
    public record Skin(Path file, Identifier texture, boolean slim) {
    }

    private static final Map<String, Skin> LOADED = new HashMap<>();
    private static int nextId;

    /** Komunikat o ostatniej zmianie (angielski klucz do Lang) albo null. */
    public static volatile String status;
    public static volatile boolean busy;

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

    /** Ustawia skin na koncie; onSuccess wola sie na watku gry. */
    public static void upload(Skin skin, boolean slim, Runnable onSuccess) {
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
                    status = "Skin changed. Rejoin to see it in game.";
                    mc.execute(onSuccess);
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
