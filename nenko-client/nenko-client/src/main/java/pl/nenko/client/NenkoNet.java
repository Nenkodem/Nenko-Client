package pl.nenko.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Polaczenie z serwerem Nenko (Cloudflare Worker): logowanie kontem Minecraft (potwierdzane przez Mojang),
 * sygnal "jestem online" i sprawdzanie, ktorzy gracze na serwerze tez uzywaja clienta.
 * Wszystko dziala w tle (osobny watek) i tylko gdy wlaczone sa "Online features".
 */
public final class NenkoNet {
    private static final String BASE = "https://nenko-api.nenkodem.workers.dev";
    private static final long PRESENCE_EVERY_MS = 60_000;
    private static final long LOOKUP_EVERY_MS = 8_000;
    private static final long AUTH_RETRY_MS = 60_000;

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final Gson GSON = new Gson();

    /** Znaczek (czcionka nenkoclient:icons, znak U+E010). */
    private static final Style BADGE_STYLE = Style.EMPTY
            .withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath("nenkoclient", "icons")))
            .withColor(0xFFFFFF);

    private static volatile String token;
    private static volatile Set<String> online = Set.of();
    private static volatile boolean busy;
    private static long lastPresence;
    private static long lastLookup;
    private static long lastAuthTry;

    private NenkoNet() {
    }

    /** Czy ten gracz uzywa Nenko Client (wedlug ostatniego sprawdzenia). */
    public static boolean isNenko(UUID id) {
        return ClientSettings.onlineFeatures && online.contains(id.toString().replace("-", ""));
    }

    /** Logo + spacja do dopisania przed nickiem. */
    public static MutableComponent badge() {
        return Component.literal("").withStyle(BADGE_STYLE).append(Component.literal(" "));
    }

    /** Wolane co tick klienta, gdy gracz jest w swiecie. */
    public static void tick(Minecraft mc) {
        if (!ClientSettings.onlineFeatures || busy || mc.getConnection() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (token == null) {
            if (now - lastAuthTry < AUTH_RETRY_MS) {
                return;
            }
            lastAuthTry = now;
            final UUID profileId = mc.getUser().getProfileId();
            final String name = mc.getUser().getName();
            final String accessToken = mc.getUser().getAccessToken();
            run(() -> authenticate(mc, profileId, name, accessToken));
            return;
        }
        if (now - lastPresence >= PRESENCE_EVERY_MS) {
            lastPresence = now;
            run(() -> post("/presence", new JsonObject(), true));
        } else if (now - lastLookup >= LOOKUP_EVERY_MS) {
            lastLookup = now;
            LocalPlayer self = mc.player;
            List<String> ids = new ArrayList<>();
            Collection<PlayerInfo> players = mc.getConnection().getOnlinePlayers();
            for (PlayerInfo info : players) {
                ids.add(info.getProfile().id().toString().replace("-", ""));
            }
            if (self != null) {
                ids.add(self.getUUID().toString().replace("-", ""));
            }
            run(() -> lookup(ids));
        }
    }

    private static void run(Runnable task) {
        busy = true;
        Thread thread = new Thread(() -> {
            try {
                task.run();
            } catch (Exception e) {
                NenkoClient.LOGGER.debug("Nenko online: blad", e);
            } finally {
                busy = false;
            }
        }, "nenko-online");
        thread.setDaemon(true);
        thread.start();
    }

    private static void authenticate(Minecraft mc, UUID profileId, String name, String accessToken) {
        try {
            JsonObject ask = new JsonObject();
            ask.addProperty("name", name);
            JsonObject challenge = post("/auth/challenge", ask, false);
            if (challenge == null) {
                return;
            }
            String serverId = challenge.get("serverId").getAsString();
            // to samo, co robi gra przy wejsciu na serwer: dowod u Mojanga, ze to Twoje konto
            mc.services().sessionService().joinServer(profileId, accessToken, serverId);
            JsonObject verify = new JsonObject();
            verify.addProperty("name", name);
            verify.addProperty("serverId", serverId);
            JsonObject result = post("/auth/verify", verify, false);
            if (result != null && result.has("token")) {
                token = result.get("token").getAsString();
                lastPresence = 0;
            }
        } catch (Exception e) {
            NenkoClient.LOGGER.debug("Nenko online: logowanie nie powiodlo sie", e);
        }
    }

    private static void lookup(List<String> ids) {
        JsonObject body = new JsonObject();
        JsonArray array = new JsonArray();
        ids.forEach(array::add);
        body.add("uuids", array);
        JsonObject result = post("/lookup", body, true);
        if (result != null && result.has("online")) {
            Set<String> set = new HashSet<>();
            for (JsonElement e : result.getAsJsonArray("online")) {
                set.add(e.getAsString());
            }
            online = set;
        }
    }

    /** POST z JSON-em; zwraca odpowiedz albo null (przy 401 zapomina token, zeby zalogowac sie od nowa). */
    private static JsonObject post(String path, JsonObject body, boolean auth) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(BASE + path))
                    .timeout(Duration.ofSeconds(10))
                    .header("content-type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(body)));
            if (auth && token != null) {
                request.header("authorization", "Bearer " + token);
            }
            HttpResponse<String> response = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401 && auth) {
                token = null;
                return null;
            }
            if (response.statusCode() != 200) {
                return null;
            }
            return GSON.fromJson(response.body(), JsonObject.class);
        } catch (Exception e) {
            return null;
        }
    }
}
