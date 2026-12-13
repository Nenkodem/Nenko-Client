package pl.nenko.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.ModuleManager;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Profile wlasne: kazdy profil to nazwa + pelny stan naszych funkcji (co wlaczone, ustawienia, pozycje HUD).
 * Aktywny profil jest na biezaco zgrany z tym, co widac w grze (przy kazdym zapisie configu).
 * Zapis: config/nenkoclient-profiles.json.
 */
public final class Profiles {
    public static final class Profile {
        public String name;
        public Map<String, String> values = new LinkedHashMap<>();

        public Profile() {
        }

        Profile(String name, Map<String, String> values) {
            this.name = name;
            this.values = new LinkedHashMap<>(values);
        }
    }

    private static final class Data {
        String active;
        List<Profile> profiles = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final List<Profile> LIST = new ArrayList<>();
    private static Profile active;
    private static ModuleManager manager;
    /** Domyslny stan wszystkich funkcji (zrobiony przed wczytaniem configu). */
    private static Map<String, String> defaults = new HashMap<>();

    private Profiles() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nenkoclient-profiles.json");
    }

    /** Wolac zaraz po utworzeniu funkcji, PRZED NenkoConfig.load. */
    public static void captureDefaults(ModuleManager m) {
        manager = m;
        defaults = NenkoConfig.snapshot(m);
    }

    /** Wolac po NenkoConfig.load: wczytuje profile (albo tworzy domyslny z aktualnego stanu). */
    public static void load() {
        LIST.clear();
        active = null;
        Path path = file();
        if (Files.exists(path)) {
            try (Reader in = Files.newBufferedReader(path)) {
                Data data = GSON.fromJson(in, Data.class);
                if (data != null && data.profiles != null) {
                    for (Profile p : data.profiles) {
                        if (p != null && p.name != null && !p.name.isBlank()) {
                            if (p.values == null) {
                                p.values = new LinkedHashMap<>();
                            }
                            LIST.add(p);
                            if (p.name.equals(data.active)) {
                                active = p;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                NenkoClient.LOGGER.warn("Nie udalo sie wczytac profili", e);
                LIST.clear();
            }
        }
        if (LIST.isEmpty()) {
            LIST.add(new Profile(Lang.tr("profile.default", "Default"), NenkoConfig.snapshot(manager)));
        }
        if (active == null) {
            active = LIST.get(0);
        }
        writeFile();
    }

    private static void writeFile() {
        Data data = new Data();
        data.active = active == null ? null : active.name;
        data.profiles = LIST;
        try (Writer out = Files.newBufferedWriter(file())) {
            GSON.toJson(data, out);
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac profili", e);
        }
    }

    /** Wolane przez NenkoConfig.save: zgrywa aktualny stan do aktywnego profilu. */
    static void onSaved() {
        if (active == null || manager == null) {
            return;
        }
        active.values = new LinkedHashMap<>(NenkoConfig.snapshot(manager));
        writeFile();
    }

    public static List<Profile> list() {
        return LIST;
    }

    public static Profile active() {
        return active;
    }

    public static boolean isActive(Profile p) {
        return p == active;
    }

    private static boolean nameFree(String name, Profile except) {
        for (Profile p : LIST) {
            if (p != except && p.name.equalsIgnoreCase(name)) {
                return false;
            }
        }
        return true;
    }

    /** Nowy profil: wszystkie funkcje w ustawieniach domyslnych. Nie przelacza na niego. */
    public static Profile create() {
        String base = Lang.tr("profile.new", "Profile");
        int n = LIST.size() + 1;
        String name = base + " " + n;
        while (!nameFree(name, null)) {
            n++;
            name = base + " " + n;
        }
        Profile p = new Profile(name, defaults);
        LIST.add(p);
        writeFile();
        return p;
    }

    /** Zmienia nazwe; false, gdy pusta albo zajeta. */
    public static boolean rename(Profile p, String name) {
        String clean = name == null ? "" : name.trim();
        if (clean.isEmpty() || !nameFree(clean, p)) {
            return false;
        }
        p.name = clean;
        writeFile();
        return true;
    }

    public static boolean canRename(Profile p, String name) {
        String clean = name == null ? "" : name.trim();
        return !clean.isEmpty() && nameFree(clean, p);
    }

    /** Usuwa profil (ostatniego nie da sie usunac). Usuniecie aktywnego przelacza na pierwszy z listy. */
    public static boolean delete(Profile p) {
        if (LIST.size() <= 1) {
            return false;
        }
        boolean wasActive = p == active;
        LIST.remove(p);
        if (wasActive) {
            active = null;
            activate(LIST.get(0));
        } else {
            writeFile();
        }
        return true;
    }

    /** Przelacza na profil: zapisuje stan do starego, resetuje funkcje do domyslnych i nakleja zapis nowego. */
    public static void activate(Profile p) {
        if (p == active) {
            return;
        }
        if (active != null) {
            active.values = new LinkedHashMap<>(NenkoConfig.snapshot(manager));
        }
        active = p;
        NenkoConfig.apply(manager, defaults);
        NenkoConfig.apply(manager, p.values);
        NenkoConfig.save(manager);
    }

    public static boolean isModuleEnabled(Profile p, Module module) {
        if (p == active) {
            return module.isEnabledRaw();
        }
        String v = p.values.get(module.getId() + ".enabled");
        if (v == null) {
            v = defaults.get(module.getId() + ".enabled");
        }
        return Boolean.parseBoolean(v);
    }

    public static void setModuleEnabled(Profile p, Module module, boolean enabled) {
        if (p == active) {
            module.setEnabled(enabled);
            NenkoConfig.save(manager);
        } else {
            p.values.put(module.getId() + ".enabled", String.valueOf(enabled));
            writeFile();
        }
    }
}
