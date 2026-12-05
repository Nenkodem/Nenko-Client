package pl.nenko.client.module.impl;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.Module;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Czat: wyszukiwarka wiadomosci (pole na gorze ekranu czatu), dluzsza historia (domyslnie 100 jak w vanilli,
 * do 5000) i glowy graczy przed wiadomoscia. Same mechanizmy siedza w mixinach (ChatComponentMixin, ChatScreenMixin).
 */
public class ChatModule extends Module {
    private static final int VANILLA_HISTORY = 100;
    private static ChatModule instance;

    /** Ostatnie zapytanie z wyszukiwarki (zostaje po zamknieciu czatu). */
    public static String query = "";

    private static final Map<UUID, Optional<Component>> HEADS = new HashMap<>();

    /** Tekst poprzedniej wiadomosci (bez licznika) i ile razy z rzedu sie powtorzyla - do stackowania. */
    private static String lastRaw = null;
    private static int lastCount = 1;

    private final BoolSetting stack;
    private final BoolSetting search;
    private final BoolSetting heads;
    private final ChoiceSetting history;

    public ChatModule() {
        super("chat", "Chat", false);
        instance = this;
        stack = addSetting(new BoolSetting("stack", "Stack repeated messages", true));
        search = addSetting(new BoolSetting("search", "Message search", true));
        heads = addSetting(new BoolSetting("heads", "Player heads", true));
        history = addSetting(new ChoiceSetting("history", "History size",
                new int[]{100, 200, 500, 1000, 2000, 5000},
                new String[]{"100 (vanilla)", "200", "500", "1000", "2000", "5000"}, 0));
    }

    public static boolean stackEnabled() {
        return instance != null && instance.isEnabled() && instance.stack.get();
    }

    /**
     * Rejestruje nowa wiadomosc. Zwraca ile razy z rzedu juz sie pojawila: 1 = nowa, 2+ = powtorzenie
     * poprzedniej (wtedy poprzednia wiadomosc jest zastepowana jedna z licznikiem [xN]).
     */
    public static int registerMessage(String raw, boolean chatHasMessages) {
        if (!raw.isBlank() && chatHasMessages && raw.equals(lastRaw)) {
            lastCount++;
        } else {
            lastRaw = raw;
            lastCount = 1;
        }
        return lastCount;
    }

    public static boolean searchEnabled() {
        return instance != null && instance.isEnabled() && instance.search.get();
    }

    /** Limit wiadomosci w historii czatu (vanilla = 100, gdy modul jest wylaczony). */
    public static int historyLimit(int vanilla) {
        return instance != null && instance.isEnabled() ? instance.history.get() : vanilla;
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    /** Dokleja glowe gracza na poczatku wiadomosci, jesli w jej poczatku jest nick kogos z serwera. */
    public static Component withHead(Component message) {
        if (instance == null || !instance.isEnabled() || !instance.heads.get() || mc.getConnection() == null) {
            return message;
        }
        String text = message.getString();
        int window = Math.min(text.length(), 48);
        PlayerInfo best = null;
        int bestPos = Integer.MAX_VALUE;
        int bestLen = 0;
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            String name = info.getProfile().name();
            if (name == null || name.isEmpty()) {
                continue;
            }
            int from = 0;
            while (true) {
                int pos = text.indexOf(name, from);
                if (pos < 0 || pos >= window) {
                    break;
                }
                boolean startOk = pos == 0 || !isNameChar(text.charAt(pos - 1));
                int end = pos + name.length();
                boolean endOk = end >= text.length() || !isNameChar(text.charAt(end));
                if (startOk && endOk) {
                    if (pos < bestPos || (pos == bestPos && name.length() > bestLen)) {
                        best = info;
                        bestPos = pos;
                        bestLen = name.length();
                    }
                    break;
                }
                from = pos + 1;
            }
        }
        if (best == null) {
            return message;
        }
        final String headName = best.getProfile().name();
        Optional<Component> head = HEADS.computeIfAbsent(best.getProfile().id(),
                id -> buildHead(headName, id));
        if (head.isEmpty()) {
            return message;
        }
        return Component.empty().append(head.get()).append(Component.literal(" ")).append(message);
    }

    /** Skladnik "object" (glowa gracza, od 1.21.9) zbudowany z JSON-a, tak jak w komendach. */
    private static Optional<Component> buildHead(String name, UUID id) {
        JsonObject obj = new JsonObject();
        obj.addProperty("object", "player");
        JsonObject player = new JsonObject();
        player.addProperty("name", name);
        JsonArray ints = new JsonArray();
        ints.add((int) (id.getMostSignificantBits() >> 32));
        ints.add((int) id.getMostSignificantBits());
        ints.add((int) (id.getLeastSignificantBits() >> 32));
        ints.add((int) id.getLeastSignificantBits());
        player.add("id", ints);
        obj.add("player", player);
        obj.addProperty("hat", true);
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, obj).result();
    }
}
