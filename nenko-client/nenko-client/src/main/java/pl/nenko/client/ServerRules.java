package pl.nenko.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;
import net.minecraft.network.chat.Component;
import pl.nenko.client.module.Module;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Serwer moze wylaczyc u graczy funkcje dajace przewage. Wlasciciel wpisuje w MOTD znacznik, np.
 * [nenko:freelook,saturation] (albo [nenko:-freelook,-saturation], albo [nenko:all]). Klient pyta serwer o
 * status zaraz po wejsciu, czyta MOTD i blokuje wskazane funkcje do wyjscia z serwera.
 * Funkcje pokazujace tylko statystyki (FPS, CPS, combo, ping...) nie moga byc blokowane.
 */
public final class ServerRules {
    /** Funkcje, ktore serwer moze wylaczyc (daja informacje albo przewage). */
    public static final Set<String> BLOCKABLE = Set.of("zoom", "fullbright", "freelook", "saturation", "tnt",
            "waypoints", "containers");

    private static final Pattern MARKER = Pattern.compile("\\[nenko:([^\\]]*)\\]", Pattern.CASE_INSENSITIVE);
    private static int generation;

    private ServerRules() {
    }

    /** Po wejsciu na serwer (watek gry). */
    public static void onJoin(Minecraft mc) {
        int gen = ++generation;
        ServerData data = mc.getCurrentServer();
        if (data == null) {
            clear(mc);
            return;
        }
        String ip = data.ip;
        Thread thread = new Thread(() -> {
            Set<String> blocked = Set.of();
            try {
                blocked = parse(readMotd(ip));
            } catch (Exception e) {
                NenkoClient.LOGGER.debug("Nenko: nie udalo sie odczytac MOTD serwera {}", ip, e);
            }
            Set<String> result = blocked;
            mc.execute(() -> {
                if (gen == generation) {
                    apply(mc, result, true);
                }
            });
        }, "nenko-motd");
        thread.setDaemon(true);
        thread.start();
    }

    /** Po wyjsciu z serwera (watek gry): wszystko wraca do ustawien gracza. */
    public static void onLeave(Minecraft mc) {
        generation++;
        clear(mc);
    }

    private static void clear(Minecraft mc) {
        apply(mc, Set.of(), false);
    }

    private static void apply(Minecraft mc, Set<String> blocked, boolean announce) {
        List<String> names = new ArrayList<>();
        for (Module module : NenkoClient.MODULES.getModules()) {
            boolean block = blocked.contains(module.getId());
            if (block && module.isEnabledRaw() && !module.isBlocked()) {
                names.add(module.getName());
            }
            module.setBlocked(block);
        }
        if (announce && !names.isEmpty() && mc.player != null) {
            mc.player.displayClientMessage(Component.literal("[Nenko] " + Lang.t("Disabled by this server") + ": "
                    + String.join(", ", names)), false);
        }
    }

    /** Zamienia tekst znacznika na zbior id funkcji do zablokowania (tylko dozwolone). */
    static Set<String> parse(String motd) {
        if (motd == null) {
            return Set.of();
        }
        Matcher m = MARKER.matcher(motd);
        java.util.HashSet<String> out = new java.util.HashSet<>();
        while (m.find()) {
            for (String part : m.group(1).split("[,; ]+")) {
                String id = part.trim().toLowerCase(Locale.ROOT);
                if (id.startsWith("-") || id.startsWith("!")) {
                    id = id.substring(1);
                }
                if (id.equals("all")) {
                    out.addAll(BLOCKABLE);
                } else if (BLOCKABLE.contains(id)) {
                    out.add(id);
                }
            }
        }
        return out;
    }

    // ---------- status serwera (Server List Ping) ----------

    private static String readMotd(String ip) throws Exception {
        ServerAddress address = ServerAddress.parseString(ip);
        InetSocketAddress target = ServerNameResolver.DEFAULT.resolveAddress(address)
                .map(r -> r.asInetSocketAddress()).orElse(null);
        if (target == null) {
            target = new InetSocketAddress(address.getHost(), address.getPort());
        }
        try (Socket socket = new Socket()) {
            socket.connect(target, 4000);
            socket.setSoTimeout(4000);
            DataOutputStream out = new DataOutputStream(socket.getOutputStream());
            DataInputStream in = new DataInputStream(socket.getInputStream());

            ByteArrayOutputStream hs = new ByteArrayOutputStream();
            DataOutputStream h = new DataOutputStream(hs);
            writeVarInt(h, 0);
            writeVarInt(h, -1);
            byte[] host = address.getHost().getBytes(StandardCharsets.UTF_8);
            writeVarInt(h, host.length);
            h.write(host);
            h.writeShort(address.getPort());
            writeVarInt(h, 1);
            writeVarInt(out, hs.size());
            out.write(hs.toByteArray());
            writeVarInt(out, 1);
            out.write(0);
            out.flush();

            readVarInt(in);
            if (readVarInt(in) != 0) {
                return "";
            }
            int len = readVarInt(in);
            if (len <= 0 || len > 1 << 20) {
                return "";
            }
            byte[] data = new byte[len];
            in.readFully(data);
            JsonObject json = JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
            StringBuilder sb = new StringBuilder();
            if (json.has("description")) {
                flatten(json.get("description"), sb);
            }
            return sb.toString().replaceAll("§.", "");
        }
    }

    private static void flatten(JsonElement e, StringBuilder sb) {
        if (e == null || e.isJsonNull()) {
            return;
        }
        if (e.isJsonPrimitive()) {
            sb.append(e.getAsString());
        } else if (e.isJsonArray()) {
            for (JsonElement item : e.getAsJsonArray()) {
                flatten(item, sb);
            }
        } else if (e.isJsonObject()) {
            JsonObject o = e.getAsJsonObject();
            if (o.has("text")) {
                sb.append(o.get("text").getAsString());
            }
            if (o.has("extra")) {
                JsonArray extra = o.getAsJsonArray("extra");
                for (JsonElement item : extra) {
                    flatten(item, sb);
                }
            }
        }
    }

    private static void writeVarInt(DataOutputStream out, int value) throws java.io.IOException {
        while ((value & ~0x7F) != 0) {
            out.write((value & 0x7F) | 0x80);
            value >>>= 7;
        }
        out.write(value);
    }

    private static int readVarInt(DataInputStream in) throws java.io.IOException {
        int value = 0;
        int shift = 0;
        while (true) {
            int b = in.readUnsignedByte();
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
            shift += 7;
            if (shift > 35) {
                throw new java.io.IOException("VarInt too big");
            }
        }
    }
}
