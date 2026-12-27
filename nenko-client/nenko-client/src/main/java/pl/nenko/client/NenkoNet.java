package pl.nenko.client;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.world.entity.player.ProfileKeyPair;
import net.minecraft.world.entity.player.ProfilePublicKey;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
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
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.nio.charset.StandardCharsets;
import java.security.Signature;
import java.util.Base64;
import java.util.function.Consumer;

/**
 * Polaczenie z serwerem Nenko (Cloudflare Worker): logowanie kontem Minecraft (potwierdzane przez Mojang),
 * sygnal "jestem online" i sprawdzanie, ktorzy gracze na serwerze tez uzywaja clienta.
 * Wszystko dziala w tle (osobny watek) i tylko gdy wlaczone sa "Online features".
 */
public final class NenkoNet {
    private static final String BASE = "https://nenko-api.nenkodem.workers.dev";
    private static final long PRESENCE_EVERY_MS = 240_000;
    /** Znany uzytkownik Nenko sprawdzamy ponownie po 5 min, reszte graczy po 15 min (nowych od razu, max co 15 s). */
    private static final long LOOKUP_RECHECK_POS_MS = 300_000;
    private static final long LOOKUP_RECHECK_NEG_MS = 900_000;
    private static final int LOOKUP_BATCH = 90;
    private static final long LOOKUP_MIN_MS = 15_000;
    /** Kiedy ostatnio sprawdzalismy danego gracza (UUID bez myslnikow) - pytamy backend tylko o nowych / przeterminowanych. */
    private static final java.util.Map<String, Long> checkedAt = new java.util.concurrent.ConcurrentHashMap<>();
    private static final long AUTH_RETRY_MS = 60_000;

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static final Gson GSON = new Gson();

    /** Znaczek (czcionka nenkoclient:icons, znak U+E010). */
    private static final Style BADGE_STYLE = Compat.iconStyle();

    public record Friend(String uuid, String name, boolean online, int unread, String last, boolean lastImage,
                         boolean lastMine) {
    }

    public record FriendsData(List<Friend> friends, List<Friend> incoming, List<Friend> outgoing) {
    }

    private record Response(int status, JsonObject json) {
    }

    private static final long FRIENDS_EVERY_MS = 60_000;
    private static final long FRIENDS_OPEN_MS = 15_000;
    private static volatile FriendsData friendsData = new FriendsData(List.of(), List.of(), List.of());
    private static boolean friendsBaseline;
    private static Set<String> prevOnline = Set.of();
    private static Set<String> prevIncoming = Set.of();
    private static java.util.Map<String, Integer> prevUnread = new java.util.HashMap<>();
    /** uuid znajomego, z ktorym czat jest teraz otwarty (dla niego nie pokazujemy powiadomien). */
    private static volatile String chatOpen;
    private static long lastFriends;

    private static volatile String status = "waiting...";
    private static volatile String token;
    private static volatile Set<String> online = Set.of();
    /** Gracze z zalozona pelerynka wg backendu (null = backend jeszcze tego nie zwrocil). */
    private static volatile Set<String> capes;
    private static volatile boolean capeSynced;
    private static volatile long capeRetryAt;
    /** Zmiana peleryny zrobiona bez polaczenia: trzeba ja wyslac, a nie nadpisac tym z konta. */
    private static volatile boolean capePending;
    private static volatile boolean busy;
    private static long lastPresence;
    /** Id ostatniej widzianej globalnej wiadomosci od wlasciciela (0 = jeszcze nie ustalone). */
    private static long globalSeen;
    private static long lastLookup;
    private static long lastAuthTry;

    private NenkoNet() {
    }

    /** Czy ten gracz uzywa Nenko Client (wedlug ostatniego sprawdzenia). */
    public static boolean isNenko(UUID id) {
        return ClientSettings.onlineFeatures && online.contains(id.toString().replace("-", ""));
    }

    /** Czy ten gracz ma zalozona peleryne (wg backendu; bez odpowiedzi backendu zakladamy, ze tak). */
    public static boolean capeWorn(UUID id) {
        Set<String> set = capes;
        return set == null || set.contains(id.toString().replace("-", ""));
    }

    /** Zapisuje na backendzie, czy peleryna jest zalozona. */
    public static void sendCape(boolean on) {
        if (!isConnected()) {
            capeSynced = false;
            capePending = true;
            return;
        }
        capePending = false;
        JsonObject body = new JsonObject();
        body.addProperty("cape", on);
        run(() -> post("/cosmetics/set", body, true));
    }

    /** Peleryna jest zapisana na koncie: kazdy profil gry bierze stan z backendu. */
    private static void fetchCape(Minecraft mc, String self) {
        JsonObject body = new JsonObject();
        JsonArray array = new JsonArray();
        array.add(self);
        body.add("uuids", array);
        JsonObject result = post("/lookup", body, true);
        if (result == null || !result.has("capes")) {
            capeSynced = false; // sprobujemy ponownie za minute
            capeRetryAt = System.currentTimeMillis() + 60_000;
            return;
        }
        boolean on = false;
        for (JsonElement e : result.getAsJsonArray("capes")) {
            on |= self.equals(e.getAsString());
        }
        final boolean worn = on;
        mc.execute(() -> {
            if (!capePending && ClientSettings.capeOn != worn) {
                ClientSettings.capeOn = worn;
                NenkoConfig.save(NenkoClient.MODULES);
            }
        });
    }

    /** Logo + spacja do dopisania przed nickiem. */
    public static MutableComponent badge() {
        return Component.empty().append(Component.literal("").withStyle(BADGE_STYLE));
    }

    /** Krotki opis, na jakim etapie logowania jest polaczenie (do diagnozy w oknie znajomych). */
    public static String status() {
        return ClientSettings.onlineFeatures ? status : "Online features are off";
    }

    /** Token sesji (null, gdy niezalogowany) - uzywany przez rozmowy (WebSocket). */
    public static String token() {
        return token;
    }

    public static boolean isConnected() {
        return ClientSettings.onlineFeatures && token != null;
    }

    public static FriendsData friends() {
        return friendsData;
    }

    /** Wolane co tick klienta (takze w menu glownym). */
    public static void tick(Minecraft mc) {
        if (!ClientSettings.onlineFeatures || busy) {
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
            final ProfileKeyPairManager keys = mc.getProfileKeyPairManager();
            run(() -> authenticate(mc, profileId, name, keys));
            return;
        }
        if (!capeSynced && now >= capeRetryAt && CapeManager.ownsSelf()) {
            capeSynced = true;
            if (capePending) {
                sendCape(ClientSettings.capeOn);
            } else {
                final String self = mc.getUser().getProfileId().toString().replace("-", "");
                run(() -> fetchCape(mc, self));
            }
            return;
        }
        if (now - lastPresence >= PRESENCE_EVERY_MS) {
            lastPresence = now;
            run(() -> post("/presence", new JsonObject(), true));
        } else if (now - lastFriends >= (mc.screen instanceof pl.nenko.client.gui.FriendsScreen ? FRIENDS_OPEN_MS : FRIENDS_EVERY_MS)) {
            lastFriends = now;
            run(NenkoNet::fetchFriends);
        } else if (mc.getConnection() != null && now - lastLookup >= LOOKUP_MIN_MS) {
            lastLookup = now;
            List<String> due = dueLookups(mc, now);
            if (!due.isEmpty()) {
                run(() -> lookup(due));
            }
        }
    }

    /** Odswieza liste znajomych od razu (np. po otwarciu okna albo po akcji). */
    public static void refreshFriends() {
        lastFriends = 0;
    }

    private static List<Friend> parseList(JsonObject json, String key) {
        List<Friend> list = new ArrayList<>();
        if (json.has(key)) {
            for (JsonElement e : json.getAsJsonArray(key)) {
                JsonObject o = e.getAsJsonObject();
                list.add(new Friend(o.get("uuid").getAsString(), o.get("name").getAsString(),
                        o.has("online") && o.get("online").getAsBoolean(),
                        o.has("unread") ? o.get("unread").getAsInt() : 0,
                        o.has("last") ? o.get("last").getAsString() : "",
                        o.has("lastImage") && o.get("lastImage").getAsBoolean(),
                        o.has("lastMine") && o.get("lastMine").getAsBoolean()));
            }
        }
        return list;
    }

    private static void fetchFriends() {
        JsonObject req = new JsonObject();
        req.addProperty("gseen", globalSeen);
        JsonObject json = post("/friends/list", req, true);
        if (json == null) {
            return;
        }
        if (json.has("global")) {
            for (JsonElement e : json.getAsJsonArray("global")) {
                String text = e.getAsJsonObject().get("text").getAsString();
                Minecraft.getInstance().execute(() -> Toasts.pushGlobal(text));
            }
        }
        if (json.has("gmax")) {
            globalSeen = Math.max(globalSeen, json.get("gmax").getAsLong());
        }
        FriendsData data = new FriendsData(parseList(json, "friends"), parseList(json, "incoming"),
                parseList(json, "outgoing"));
        Set<String> nowOnline = new HashSet<>();
        for (Friend f : data.friends()) {
            if (f.online()) {
                nowOnline.add(f.uuid());
            }
        }
        Set<String> nowIncoming = new HashSet<>();
        for (Friend f : data.incoming()) {
            nowIncoming.add(f.uuid());
        }
        if (friendsBaseline) {
            for (Friend f : data.friends()) {
                if (f.online() && !prevOnline.contains(f.uuid())) {
                    Toasts.push(f.uuid(), f.name(), Lang.tr("friends.toast.online", "is online"));
                }
            }
            for (Friend f : data.friends()) {
                int before = prevUnread.getOrDefault(f.uuid(), 0);
                if (f.unread() > before && !f.uuid().equals(chatOpen)) {
                    if (f.lastImage()) {
                        Toasts.push(f.uuid(), f.name(), Lang.tr("friends.toast.image", "sent an image"));
                    } else if (f.last() == null || f.last().isEmpty()) {
                        Toasts.push(f.uuid(), f.name(), Lang.tr("friends.toast.message", "sent you a message"));
                    } else {
                        Toasts.pushMessage(f.uuid(), f.name(), f.last());
                    }
                }
            }
            for (Friend f : data.incoming()) {
                if (!prevIncoming.contains(f.uuid()) && !ClientSettings.hideFriendRequests) {
                    Toasts.push(f.uuid(), f.name(), Lang.tr("friends.toast.request", "sent you a friend request"));
                }
            }
        }
        friendsBaseline = true;
        java.util.Map<String, Integer> unread = new java.util.HashMap<>();
        for (Friend f : data.friends()) {
            unread.put(f.uuid(), f.unread());
        }
        prevUnread = unread;
        prevOnline = nowOnline;
        prevIncoming = nowIncoming;
        friendsData = data;
    }

    /** Wlasciciel: wiadomosc globalna do wszystkich online (serwer sprawdza uprawnienia). */
    public static void sendGlobal(String text, Consumer<String> done) {
        JsonObject body = new JsonObject();
        body.addProperty("text", text);
        Thread thread = new Thread(() -> {
            Response r = postRaw("/admin/broadcast", body, true);
            String result = r == null ? "offline" : (r.status() == 200 ? "ok" : (r.status() == 403 ? "forbidden" : "error"));
            Minecraft.getInstance().execute(() -> done.accept(result));
        }, "nenko-global");
        thread.setDaemon(true);
        thread.start();
    }

    public static void setChatOpen(String uuid) {
        chatOpen = uuid;
    }

    /** Wywolanie API w tle; done dostaje JSON odpowiedzi (przy statusie 200) albo null i jest wolane na watku gry. */
    public static void callJson(String path, JsonObject body, Consumer<JsonObject> done) {
        Thread thread = new Thread(() -> {
            Response r = postRaw(path, body, true);
            JsonObject json = r != null && r.status() == 200 ? r.json() : null;
            Minecraft.getInstance().execute(() -> done.accept(json));
        }, "nenko-call");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Dodaje znajomego po nicku: uuid sprawdzamy u Mojanga (gra robi to sama), wiec osoba nie musi miec Nenko Client.
     * done: "sent", "accepted", "already", "not_found", "self", "offline", "error".
     */
    public static void addFriendByName(String name, Consumer<String> done) {
        Minecraft mc = Minecraft.getInstance();
        Thread thread = new Thread(() -> {
            String result;
            try {
                String[] found = Compat.lookupProfile(mc, name);
                if (found == null) {
                    result = "not_found";
                } else {
                    JsonObject body = new JsonObject();
                    body.addProperty("name", found[0]);
                    body.addProperty("uuid", found[1]);
                    Response r = postRaw("/friends/add", body, true);
                    if (r == null) {
                        result = "offline";
                    } else if (r.json() != null && r.json().has("result")) {
                        result = r.json().get("result").getAsString();
                        lastFriends = 0;
                    } else if (r.json() != null && r.json().has("error")) {
                        result = r.json().get("error").getAsString();
                    } else {
                        result = "error";
                    }
                }
            } catch (Exception e) {
                NenkoClient.LOGGER.warn("Nenko online: nie udalo sie sprawdzic nicku", e);
                result = "error";
            }
            final String finalResult = result;
            mc.execute(() -> done.accept(finalResult));
        }, "nenko-friends");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Akcja na znajomych w tle: path = /friends/add (body: name), /friends/accept lub /friends/remove (body: uuid).
     * done dostaje wynik ("sent", "accepted", "already", "removed") albo kod bledu ("not_found", "self", ...).
     */
    public static void friendAction(String path, String key, String value, Consumer<String> done) {
        JsonObject body = new JsonObject();
        body.addProperty(key, value);
        Thread thread = new Thread(() -> {
            Response r = postRaw(path, body, true);
            String result;
            if (r == null) {
                result = "offline";
            } else if (r.json() != null && r.json().has("result")) {
                result = r.json().get("result").getAsString();
            } else if (r.json() != null && r.json().has("error")) {
                result = r.json().get("error").getAsString();
            } else {
                result = "error";
            }
            if (r != null && r.status() == 200) {
                lastFriends = 0;
            }
            Minecraft.getInstance().execute(() -> done.accept(result));
        }, "nenko-friends");
        thread.setDaemon(true);
        thread.start();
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

    private static void authenticate(Minecraft mc, UUID profileId, String name,
                                     ProfileKeyPairManager keys) {
        try {
            status = "step 1/3: asking server for challenge...";
            JsonObject ask = new JsonObject();
            ask.addProperty("name", name);
            Response challenge = postRaw("/auth/challenge", ask, false);
            if (challenge == null) {
                status = "step 1/3 failed: cannot reach nenko-api (no response)";
                return;
            }
            if (challenge.status() != 200 || challenge.json() == null || !challenge.json().has("serverId")) {
                status = "step 1/3 failed: HTTP " + challenge.status() + " " + challenge.json();
                return;
            }
            String serverId = challenge.json().get("serverId").getAsString();

            status = "step 2/3: preparing profile key...";
            Optional<ProfileKeyPair> pair = keys.prepareKeyPair().get(15, TimeUnit.SECONDS);
            if (pair.isEmpty()) {
                status = "step 2/3 failed: this account has no profile key (chat signing unavailable)";
                return;
            }
            ProfilePublicKey.Data data = pair.get().publicKey().data();
            Signature signer = Signature.getInstance("SHA256withRSA");
            signer.initSign(pair.get().privateKey());
            signer.update(serverId.getBytes(StandardCharsets.UTF_8));
            byte[] signature = signer.sign();

            status = "step 3/3: verifying...";
            JsonObject verify = new JsonObject();
            Base64.Encoder b64 = Base64.getEncoder();
            verify.addProperty("name", name);
            verify.addProperty("uuid", profileId.toString().replace("-", ""));
            verify.addProperty("serverId", serverId);
            verify.addProperty("expiresAt", data.expiresAt().toEpochMilli());
            verify.addProperty("publicKey", b64.encodeToString(data.key().getEncoded()));
            verify.addProperty("keySignature", b64.encodeToString(data.keySignature()));
            verify.addProperty("signature", b64.encodeToString(signature));
            Response result = postRaw("/auth/verify", verify, false);
            if (result == null) {
                status = "step 3/3 failed: no response";
                return;
            }
            if (result.status() == 200 && result.json() != null && result.json().has("token")) {
                token = result.json().get("token").getAsString();
                lastPresence = 0;
                status = "connected";
            } else {
                status = "step 3/3 failed: HTTP " + result.status() + " " + result.json();
            }
        } catch (Exception e) {
            status = "login failed: " + e;
            NenkoClient.LOGGER.warn("Nenko online: logowanie nie powiodlo sie", e);
        }
    }

    /** Gracze z listy serwera (i ja), o ktorych trzeba zapytac backend: nowi albo z przeterminowanym wynikiem. */
    private static List<String> dueLookups(Minecraft mc, long now) {
        List<String> due = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        List<String> all = new ArrayList<>();
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            all.add(Compat.playerUuid(info));
        }
        if (mc.player != null) {
            all.add(mc.player.getUUID().toString().replace("-", ""));
        }
        Set<String> on = online;
        for (String id : all) {
            if (!seen.add(id)) {
                continue;
            }
            Long t = checkedAt.get(id);
            long ttl = on.contains(id) ? LOOKUP_RECHECK_POS_MS : LOOKUP_RECHECK_NEG_MS;
            if (t == null || now - t > ttl) {
                due.add(id);
            }
        }
        if (checkedAt.size() > 3000) {
            checkedAt.keySet().retainAll(seen);
        }
        return due;
    }

    private static void lookup(List<String> ids) {
        for (int from = 0; from < ids.size(); from += LOOKUP_BATCH) {
            List<String> batch = ids.subList(from, Math.min(ids.size(), from + LOOKUP_BATCH));
            JsonObject body = new JsonObject();
            JsonArray array = new JsonArray();
            batch.forEach(array::add);
            body.add("uuids", array);
            JsonObject result = post("/lookup", body, true);
            long now = System.currentTimeMillis();
            if (result != null && result.has("online")) {
                Set<String> set = new HashSet<>(online);
                set.removeAll(batch);
                for (JsonElement e : result.getAsJsonArray("online")) {
                    set.add(e.getAsString());
                }
                online = set;
                if (result.has("capes")) {
                    Set<String> c = capes == null ? new HashSet<>() : new HashSet<>(capes);
                    c.removeAll(batch);
                    for (JsonElement e : result.getAsJsonArray("capes")) {
                        c.add(e.getAsString());
                    }
                    capes = c;
                }
                for (String id : batch) {
                    checkedAt.put(id, now);
                }
            } else {
                // blad: ponowna proba za ok. minute
                for (String id : batch) {
                    checkedAt.put(id, now - LOOKUP_RECHECK_NEG_MS + 60_000);
                }
                return;
            }
        }
    }

    /** POST z JSON-em; zwraca odpowiedz albo null (przy 401 zapomina token, zeby zalogowac sie od nowa). */
    private static JsonObject post(String path, JsonObject body, boolean auth) {
        Response r = postRaw(path, body, auth);
        return r != null && r.status() == 200 ? r.json() : null;
    }

    private static Response postRaw(String path, JsonObject body, boolean auth) {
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
            }
            JsonObject json = null;
            try {
                json = GSON.fromJson(response.body(), JsonObject.class);
            } catch (Exception ignored) {
                // odpowiedz bez JSON-a
            }
            return new Response(response.statusCode(), json);
        } catch (Exception e) {
            NenkoClient.LOGGER.warn("Nenko online: zadanie {} nie powiodlo sie", path, e);
            if (token == null) {
                status = "network error: " + e;
            }
            return null;
        }
    }
}
