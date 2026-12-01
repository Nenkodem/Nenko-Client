package pl.nenko.client;

import net.fabricmc.loader.api.FabricLoader;
import pl.nenko.client.module.HudWidget;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.ModuleManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Zapis i odczyt ustawien (wlaczone funkcje, pozycje HUD, skala) do pliku w folderze config. */
public final class NenkoConfig {
    public static final float MIN_SCALE = 1.0f;
    public static final float MAX_SCALE = 4.0f;

    /** Skala calego HUD. */
    public static float scale = 2.0f;

    private NenkoConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nenkoclient.properties");
    }

    public static void setScale(float value) {
        scale = Math.max(MIN_SCALE, Math.min(MAX_SCALE, Math.round(value * 4f) / 4f));
    }

    public static void load(ModuleManager manager) {
        Path path = file();
        if (!Files.exists(path)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie wczytac ustawien", e);
            return;
        }

        try {
            setScale(Float.parseFloat(props.getProperty("scale", String.valueOf(scale))));
        } catch (NumberFormatException ignored) {
            // zostaje domyslna skala
        }

        for (Module module : manager.getModules()) {
            String enabled = props.getProperty(module.getId() + ".enabled");
            if (enabled != null) {
                module.setEnabled(Boolean.parseBoolean(enabled));
            }
            if (module instanceof HudWidget widget) {
                try {
                    int x = Integer.parseInt(props.getProperty(module.getId() + ".x", String.valueOf(widget.getX())));
                    int y = Integer.parseInt(props.getProperty(module.getId() + ".y", String.valueOf(widget.getY())));
                    widget.setPosition(x, y);
                } catch (NumberFormatException ignored) {
                    // zostaja domyslne pozycje
                }
            }
        }
    }

    public static void save(ModuleManager manager) {
        Properties props = new Properties();
        props.setProperty("scale", String.valueOf(scale));
        for (Module module : manager.getModules()) {
            props.setProperty(module.getId() + ".enabled", String.valueOf(module.isEnabled()));
            if (module instanceof HudWidget widget) {
                props.setProperty(module.getId() + ".x", String.valueOf(widget.getX()));
                props.setProperty(module.getId() + ".y", String.valueOf(widget.getY()));
            }
        }
        try (OutputStream out = Files.newOutputStream(file())) {
            props.store(out, "Nenko Client");
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac ustawien", e);
        }
    }
}
