package pl.nenko.client.gui;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.NenkoNet;

import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/** Glowy graczy oraz zrzuty ekranu w czacie (pobieranie, wysylanie, tekstury). */
public final class ChatImages {
    public record Tex(Identifier id, int w, int h) {
    }

    private static final int MAX_BASE64 = 1_300_000;
    private static final Map<Long, Tex> REMOTE = new ConcurrentHashMap<>();
    private static final Set<Long> LOADING = new HashSet<>();
    private static final Map<String, Tex> THUMBS = new ConcurrentHashMap<>();
    private static final Set<String> THUMB_LOADING = ConcurrentHashMap.newKeySet();
    private static final Map<String, PlayerSkin> SKINS = new ConcurrentHashMap<>();
    private static final Set<String> SKIN_LOADING = ConcurrentHashMap.newKeySet();
    private static int counter;

    private ChatImages() {
    }

    // ---------- glowy ----------

    private static UUID parseUuid(String hex) {
        String h = hex.replace("-", "");
        if (h.length() != 32) {
            return null;
        }
        return UUID.fromString(h.substring(0, 8) + "-" + h.substring(8, 12) + "-" + h.substring(12, 16) + "-"
                + h.substring(16, 20) + "-" + h.substring(20));
    }

    public static void head(GuiGraphics graphics, String uuid, String name, int x, int y, int size) {
        PlayerSkin skin = SKINS.get(uuid);
        if (skin == null) {
            requestSkin(uuid, name);
            UUID id = parseUuid(uuid);
            skin = DefaultPlayerSkin.get(id != null ? id : UUID.randomUUID());
        }
        PlayerFaceRenderer.draw(graphics, skin, x, y, size);
    }

    private static void requestSkin(String uuid, String name) {
        if (!SKIN_LOADING.add(uuid)) {
            return;
        }
        UUID id = parseUuid(uuid);
        if (id == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() != null ? mc.getConnection().getPlayerInfo(id) : null;
        if (info != null) {
            SKINS.put(uuid, info.getSkin());
            return;
        }
        Thread thread = new Thread(() -> {
            try {
                pl.nenko.client.Compat.fetchSkin(mc, id, name, s -> SKINS.put(uuid, s));
            } catch (Exception e) {
                NenkoClient.LOGGER.warn("Nenko: nie udalo sie pobrac skina {}", name, e);
            }
        }, "nenko-skin");
        thread.setDaemon(true);
        thread.start();
    }

    // ---------- tekstury ----------

    private static Tex register(String key, NativeImage image) {
        Identifier id = Identifier.fromNamespaceAndPath("nenkoclient", "img/" + key);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> key, image));
        return new Tex(id, image.getWidth(), image.getHeight());
    }

    /** Tekstura, ktorej piksele mozna zmieniac (edytor zrzutow): po zmianach wywolaj dyn().upload(). */
    public record Editable(Tex tex, DynamicTexture dyn) {
    }

    public static Editable registerEditable(String key, NativeImage image) {
        Identifier id = Identifier.fromNamespaceAndPath("nenkoclient", "img/" + key);
        DynamicTexture dyn = new DynamicTexture(() -> key, image);
        Minecraft.getInstance().getTextureManager().register(id, dyn);
        return new Editable(new Tex(id, image.getWidth(), image.getHeight()), dyn);
    }

    public static void draw(GuiGraphics graphics, Tex tex, int x, int y, int w, int h) {
        graphics.blit(RenderPipelines.GUI_TEXTURED, tex.id(), x, y, 0f, 0f, w, h, tex.w(), tex.h(), tex.w(), tex.h());
    }

    private static NativeImage scaled(NativeImage src, int maxW, int maxH) {
        double k = Math.min(1.0, Math.min((double) maxW / src.getWidth(), (double) maxH / src.getHeight()));
        int w = Math.max(1, (int) Math.round(src.getWidth() * k));
        int h = Math.max(1, (int) Math.round(src.getHeight() * k));
        if (w == src.getWidth() && h == src.getHeight()) {
            return src;
        }
        NativeImage dst = new NativeImage(w, h, false);
        // usrednianie blokow pikseli (resizeSubRectTo bierze tylko najblizszy piksel = poszarpany obraz)
        int sw = src.getWidth();
        int sh = src.getHeight();
        for (int y = 0; y < h; y++) {
            int y0 = (int) ((long) y * sh / h);
            int y1 = Math.max(y0 + 1, (int) ((long) (y + 1) * sh / h));
            for (int x = 0; x < w; x++) {
                int x0 = (int) ((long) x * sw / w);
                int x1 = Math.max(x0 + 1, (int) ((long) (x + 1) * sw / w));
                long ca = 0, cr = 0, cg = 0, cb = 0;
                int n = 0;
                for (int yy = y0; yy < y1 && yy < sh; yy++) {
                    for (int xx = x0; xx < x1 && xx < sw; xx++) {
                        int c = src.getPixel(xx, yy);
                        ca += c >>> 24;
                        cr += (c >> 16) & 255;
                        cg += (c >> 8) & 255;
                        cb += c & 255;
                        n++;
                    }
                }
                if (n == 0) {
                    n = 1;
                }
                dst.setPixel(x, y, ((int) (ca / n) << 24) | ((int) (cr / n) << 16) | ((int) (cg / n) << 8) | (int) (cb / n));
            }
        }
        src.close();
        return dst;
    }

    // ---------- obrazy z czatu ----------

    /** Zwraca teksture obrazu o danym id albo null (wtedy zaczyna pobieranie). */
    public static Tex remote(long imageId) {
        Tex t = REMOTE.get(imageId);
        if (t != null) {
            return t;
        }
        if (LOADING.add(imageId)) {
            byte[] local = pl.nenko.client.ChatStore.loadImage(imageId);
            if (local != null) {
                try {
                    REMOTE.put(imageId, register("r" + imageId, NativeImage.read(new ByteArrayInputStream(local))));
                    return REMOTE.get(imageId);
                } catch (Exception e) {
                    // uszkodzony plik: pobierz ponownie z serwera
                }
            }
            JsonObject body = new JsonObject();
            body.addProperty("id", imageId);
            NenkoNet.callJson("/chat/image", body, json -> {
                if (json == null || !json.has("data")) {
                    LOADING.remove(imageId);
                    return;
                }
                try {
                    byte[] bytes = Base64.getDecoder().decode(json.get("data").getAsString());
                    NativeImage img = NativeImage.read(new ByteArrayInputStream(bytes));
                    pl.nenko.client.ChatStore.saveImage(imageId, bytes);
                    REMOTE.put(imageId, register("r" + imageId, img));
                } catch (Exception e) {
                    NenkoClient.LOGGER.warn("Nenko: zly obraz z czatu", e);
                }
            });
        }
        return null;
    }

    // ---------- zrzuty z dysku ----------

    public static List<Path> latestScreenshots(int count) {
        Path dir = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
        if (!Files.isDirectory(dir)) {
            return new ArrayList<>();
        }
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .limit(count).toList();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    /** Zwalnia wszystkie miniatury zrzutow (galeria po zamknieciu), zeby nie zajmowaly pamieci. */
    public static void releaseThumbs() {
        for (Tex tex : THUMBS.values()) {
            Minecraft.getInstance().getTextureManager().release(tex.id());
        }
        THUMBS.clear();
        THUMB_LOADING.clear();
    }

    /** Miniatura zrzutu (laduje w tle, do tego czasu null). */
    public static Tex thumb(Path file) {
        String key = file.toString();
        Tex t = THUMBS.get(key);
        if (t != null) {
            return t;
        }
        if (THUMB_LOADING.add(key)) {
            Thread thread = new Thread(() -> {
                try (var in = Files.newInputStream(file)) {
                    NativeImage img = scaled(NativeImage.read(in), 480, 270);
                    Minecraft.getInstance().execute(() -> THUMBS.put(key, register("t" + (counter++), img)));
                } catch (Exception e) {
                    NenkoClient.LOGGER.warn("Nenko: miniatura {} nie wczytana", file, e);
                }
            }, "nenko-thumb");
            thread.setDaemon(true);
            thread.start();
        }
        return null;
    }

    /** Zmniejsza zrzut, wysyla znajomemu; done dostaje true/false na watku gry. */
    public static void send(Path file, String friendUuid, Consumer<Boolean> done) {
        Minecraft mc = Minecraft.getInstance();
        Thread thread = new Thread(() -> {
            String data = null;
            int[][] sizes = {{854, 480}, {640, 360}, {480, 270}};
            for (int[] size : sizes) {
                Path tmp = null;
                try (var in = Files.newInputStream(file)) {
                    NativeImage img = scaled(NativeImage.read(in), size[0], size[1]);
                    tmp = Files.createTempFile("nenko", ".png");
                    img.writeToFile(tmp);
                    img.close();
                    String b64 = Base64.getEncoder().encodeToString(Files.readAllBytes(tmp));
                    if (b64.length() <= MAX_BASE64) {
                        data = b64;
                        break;
                    }
                } catch (Exception e) {
                    NenkoClient.LOGGER.warn("Nenko: nie udalo sie przygotowac zrzutu", e);
                    break;
                } finally {
                    if (tmp != null) {
                        try {
                            Files.deleteIfExists(tmp);
                        } catch (Exception ignored) {
                            // brak
                        }
                    }
                }
            }
            if (data == null) {
                mc.execute(() -> done.accept(false));
                return;
            }
            JsonObject body = new JsonObject();
            body.addProperty("uuid", friendUuid);
            body.addProperty("data", data);
            NenkoNet.callJson("/chat/send_image", body, json -> done.accept(json != null));
        }, "nenko-send-image");
        thread.setDaemon(true);
        thread.start();
    }
}
