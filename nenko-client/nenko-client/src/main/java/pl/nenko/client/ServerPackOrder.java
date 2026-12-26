package pl.nenko.client;

import net.minecraft.server.packs.repository.Pack;

import java.util.ArrayList;
import java.util.List;

/** Wlasne paczki gracza ustawione nad paczkami serwera zostaja tam takze po ponownym wejsciu na serwer. */
public final class ServerPackOrder {
    private ServerPackOrder() {
    }

    public static boolean isServer(String id) {
        return id.equals("server") || id.startsWith("server/");
    }

    /** Zapamietuje, ktore paczki sa nad paczka serwera. topFirst: lista z ekranu, od gory. */
    public static void remember(List<Pack> topFirst) {
        int first = -1;
        for (int i = 0; i < topFirst.size() && first < 0; i++) {
            if (isServer(topFirst.get(i).getId())) {
                first = i;
            }
        }
        if (first < 0) {
            return;
        }
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < first; i++) {
            ids.add(topFirst.get(i).getId());
        }
        String joined = String.join("\n", ids);
        if (!joined.equals(ClientSettings.packsAboveServer)) {
            ClientSettings.packsAboveServer = joined;
            NenkoConfig.save(NenkoClient.MODULES);
        }
    }

    /** Przenosi zapamietane paczki za ostatnia paczke serwera (czyli wyzej). bottomFirst: kolejnosc gry. */
    public static List<Pack> apply(List<Pack> bottomFirst) {
        if (ClientSettings.packsAboveServer.isEmpty()) {
            return bottomFirst;
        }
        List<String> above = List.of(ClientSettings.packsAboveServer.split("\n"));
        List<Pack> rest = new ArrayList<>();
        List<Pack> moved = new ArrayList<>();
        for (Pack pack : bottomFirst) {
            (above.contains(pack.getId()) ? moved : rest).add(pack);
        }
        int last = -1;
        for (int i = 0; i < rest.size(); i++) {
            if (isServer(rest.get(i).getId())) {
                last = i;
            }
        }
        if (last < 0 || moved.isEmpty()) {
            return bottomFirst;
        }
        rest.addAll(last + 1, moved);
        return rest;
    }
}
