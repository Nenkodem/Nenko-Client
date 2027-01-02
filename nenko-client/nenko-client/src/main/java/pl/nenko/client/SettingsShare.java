package pl.nenko.client;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Wspolne ustawienia miedzy wersjami: przy wlaczonej opcji kopie options.txt i plikow Nenko Client leza
 * w folderze uzytkownika (.nenkoclient/shared), a nowa instalacja (bez wlasnego configu Nenko) je przejmuje.
 */
public final class SettingsShare {
    private static final String MAIN = "nenkoclient.properties";
    private static final String OPTIONS = "options.txt";
    private static final String[] EXTRA = {"nenkoclient-profiles.json", "nenkoclient_crosshair.txt"};

    private SettingsShare() {
    }

    private static Path shared() {
        return Path.of(System.getProperty("user.home"), ".nenkoclient", "shared");
    }

    private static Path config() {
        return FabricLoader.getInstance().getConfigDir();
    }

    private static Path gameOptions() {
        return config().toAbsolutePath().getParent().resolve(OPTIONS);
    }

    /** Wywolywane przed wczytaniem configu. */
    public static void importIfNew() {
        try {
            if (Files.exists(config().resolve(MAIN)) || !Files.exists(shared().resolve(MAIN))) {
                return;
            }
            Files.createDirectories(config());
            for (String name : EXTRA) {
                copy(shared().resolve(name), config().resolve(name));
            }
            if (Files.exists(shared().resolve(OPTIONS))) {
                // poprzednie ustawienia gry zostaja obok jako kopia
                copy(gameOptions(), gameOptions().resolveSibling("options.txt.before-nenko"));
                copy(shared().resolve(OPTIONS), gameOptions());
                Minecraft mc = Minecraft.getInstance();
                if (mc != null && mc.options != null) {
                    mc.options.load(); // na niektorych loaderach gra wczytala je juz wczesniej
                }
            }
            copy(shared().resolve(MAIN), config().resolve(MAIN));
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie przejac wspolnych ustawien", e);
        }
    }

    /** Opcje gry Minecraft zapisuje sam, wiec kopiujemy je jeszcze raz przy wylaczaniu. */
    public static void start() {
        export();
        Runtime.getRuntime().addShutdownHook(new Thread(SettingsShare::export, "Nenko settings share"));
    }

    public static void export() {
        if (!ClientSettings.shareSettings) {
            return;
        }
        try {
            Files.createDirectories(shared());
            copy(config().resolve(MAIN), shared().resolve(MAIN));
            copy(gameOptions(), shared().resolve(OPTIONS));
            for (String name : EXTRA) {
                copy(config().resolve(name), shared().resolve(name));
            }
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac wspolnych ustawien", e);
        }
    }

    /** Po wylaczeniu opcji nowe instalacje niczego nie przejmuja. */
    public static void remove() {
        try {
            Files.deleteIfExists(shared().resolve(MAIN));
            Files.deleteIfExists(shared().resolve(OPTIONS));
            for (String name : EXTRA) {
                Files.deleteIfExists(shared().resolve(name));
            }
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie usunac wspolnych ustawien", e);
        }
    }

    private static void copy(Path from, Path to) throws IOException {
        if (Files.exists(from)) {
            Files.copy(from, to, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
