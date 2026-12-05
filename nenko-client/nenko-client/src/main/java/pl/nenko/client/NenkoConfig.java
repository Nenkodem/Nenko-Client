package pl.nenko.client;

import net.fabricmc.loader.api.FabricLoader;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.ChoiceSetting;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.HudWidget;
import pl.nenko.client.module.Module;
import pl.nenko.client.module.ModuleManager;
import pl.nenko.client.module.NumberSetting;
import pl.nenko.client.module.Setting;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Zapis i odczyt ustawien (wlaczone funkcje, pozycje i skale elementow HUD, ustawienia funkcji)
 * do pliku w folderze config. Klawisze zapisuje sam Minecraft.
 */
public final class NenkoConfig {
    private NenkoConfig() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nenkoclient.properties");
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

        String language = props.getProperty("client.language", "auto");
        try {
            Lang.setOverride("auto".equals(language) ? null : Lang.Language.valueOf(language));
        } catch (IllegalArgumentException ignored) {
            Lang.setOverride(null);
        }
        ClientSettings.menuAnimations = Boolean.parseBoolean(props.getProperty("client.menuanim", "true"));

        for (Module module : manager.getModules()) {
            String enabled = props.getProperty(module.getId() + ".enabled");
            if (enabled != null) {
                module.setEnabled(Boolean.parseBoolean(enabled));
            }
            for (Setting setting : module.getSettings()) {
                if (setting instanceof BoolSetting bool) {
                    String value = props.getProperty(module.getId() + "." + setting.getId());
                    if (value != null) {
                        bool.set(Boolean.parseBoolean(value));
                    }
                } else if (setting instanceof NumberSetting number) {
                    String value = props.getProperty(module.getId() + "." + setting.getId());
                    if (value != null) {
                        try {
                            number.set(Integer.parseInt(value.trim()));
                        } catch (NumberFormatException ignored) {
                            // zostaje domyslna wartosc
                        }
                    }
                } else if (setting instanceof ChoiceSetting choice) {
                    String value = props.getProperty(module.getId() + "." + setting.getId());
                    if (value != null) {
                        try {
                            choice.set(Integer.parseInt(value));
                        } catch (NumberFormatException ignored) {
                            // zostaje domyslna wartosc
                        }
                    }
                } else if (setting instanceof ColorSetting color) {
                    String value = props.getProperty(module.getId() + "." + setting.getId());
                    if (value != null) {
                        try {
                            color.set((int) Long.parseLong(value, 16));
                        } catch (NumberFormatException ignored) {
                            // zostaje domyslny kolor
                        }
                    }
                }
            }
            if (module instanceof HudWidget widget) {
                try {
                    int x = Integer.parseInt(props.getProperty(module.getId() + ".x", String.valueOf(widget.getX())));
                    int y = Integer.parseInt(props.getProperty(module.getId() + ".y", String.valueOf(widget.getY())));
                    widget.setPosition(x, y);
                    widget.setScale(Float.parseFloat(
                            props.getProperty(module.getId() + ".scale", String.valueOf(widget.getScale()))));
                } catch (NumberFormatException ignored) {
                    // zostaja domyslne wartosci
                }
            }
        }
    }

    public static void save(ModuleManager manager) {
        Properties props = new Properties();
        props.setProperty("client.language", Lang.getOverride() == null ? "auto" : Lang.getOverride().name());
        props.setProperty("client.menuanim", String.valueOf(ClientSettings.menuAnimations));
        for (Module module : manager.getModules()) {
            props.setProperty(module.getId() + ".enabled", String.valueOf(module.isEnabled()));
            for (Setting setting : module.getSettings()) {
                if (setting instanceof BoolSetting bool) {
                    props.setProperty(module.getId() + "." + setting.getId(), String.valueOf(bool.get()));
                } else if (setting instanceof NumberSetting number) {
                    props.setProperty(module.getId() + "." + setting.getId(), String.valueOf(number.get()));
                } else if (setting instanceof ChoiceSetting choice) {
                    props.setProperty(module.getId() + "." + setting.getId(), String.valueOf(choice.get()));
                } else if (setting instanceof ColorSetting color) {
                    props.setProperty(module.getId() + "." + setting.getId(),
                            String.format("%08X", color.get()));
                }
            }
            if (module instanceof HudWidget widget) {
                props.setProperty(module.getId() + ".x", String.valueOf(widget.getX()));
                props.setProperty(module.getId() + ".y", String.valueOf(widget.getY()));
                props.setProperty(module.getId() + ".scale", String.valueOf(widget.getScale()));
            }
        }
        try (OutputStream out = Files.newOutputStream(file())) {
            props.store(out, "Nenko Client");
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac ustawien", e);
        }
    }
}
