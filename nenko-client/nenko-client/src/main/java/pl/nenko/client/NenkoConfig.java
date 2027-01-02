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
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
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
        ClientSettings.micDevice = props.getProperty("client.mic", "");
        ClientSettings.pauseInMenus = Boolean.parseBoolean(props.getProperty("client.menupause", "true"));
        ClientSettings.noiseSuppression = Boolean.parseBoolean(props.getProperty("client.denoise", "true"));
        ClientSettings.pushToTalk = Boolean.parseBoolean(props.getProperty("client.ptt", "false"));
        ClientSettings.hideFriendRequests = Boolean.parseBoolean(props.getProperty("client.hiderequests", "false"));
        ClientSettings.dnd = Boolean.parseBoolean(props.getProperty("client.dnd", "false"));
        ClientSettings.backgroundLoading = Boolean.parseBoolean(props.getProperty("client.bgloading", "false"));
        ClientSettings.packsAboveServer = props.getProperty("client.packsabove", "");
        ClientSettings.noTextureRotation = Boolean.parseBoolean(props.getProperty("client.norotation", "false"));
        ClientSettings.distanceLimits = Boolean.parseBoolean(props.getProperty("client.distlimits", "false"));
        ClientSettings.screenshotManager = Boolean.parseBoolean(props.getProperty("client.shotmanager", "true"));
        ClientSettings.borderless = Boolean.parseBoolean(props.getProperty("client.borderless", "true"));
        ClientSettings.serverPreview = Boolean.parseBoolean(props.getProperty("client.srvprev", "true"));
        ClientSettings.nenkoMenu = Boolean.parseBoolean(props.getProperty("client.nmenu", "true"));
        ClientSettings.nenkoPause = Boolean.parseBoolean(props.getProperty("client.npause", "true"));
        ClientSettings.capeOn = Boolean.parseBoolean(props.getProperty("client.cape", "false"));
        String[] slots = props.getProperty("client.emoteslots", "").split(",", -1);
        if (slots.length == ClientSettings.emoteSlots.length) {
            System.arraycopy(slots, 0, ClientSettings.emoteSlots, 0, slots.length);
        }
        ClientSettings.minecraftFont = Boolean.parseBoolean(props.getProperty("client.mcfont", "false"));
        ClientSettings.blackTheme = Boolean.parseBoolean(props.getProperty("client.blacktheme", "false"));
        Theme.setBlack(ClientSettings.blackTheme);
        ClientSettings.shareSettings = Boolean.parseBoolean(props.getProperty("client.share", "false"));
        ClientSettings.dynamicFps = Boolean.parseBoolean(props.getProperty("client.dynfps", "false"));
        ClientSettings.dynFpsInactive = clampFps(props.getProperty("client.dynfps.inactive"), 15);
        ClientSettings.dynFpsMinimized = clampFps(props.getProperty("client.dynfps.min"), 5);
        Map<String, String> values = new HashMap<>();
        for (String key : props.stringPropertyNames()) {
            values.put(key, props.getProperty(key));
        }
        apply(manager, values);
    }

    /** Stan wszystkich funkcji (wlaczone, ustawienia, pozycje HUD) jako klucz -> wartosc. Bez ustawien klienta. */
    public static Map<String, String> snapshot(ModuleManager manager) {
        Map<String, String> map = new LinkedHashMap<>();
        for (Module module : manager.getModules()) {
            String id = module.getId();
            map.put(id + ".enabled", String.valueOf(module.isEnabledRaw()));
            for (Setting setting : module.getSettings()) {
                if (setting instanceof BoolSetting bool) {
                    map.put(id + "." + setting.getId(), String.valueOf(bool.get()));
                } else if (setting instanceof NumberSetting number) {
                    map.put(id + "." + setting.getId(), String.valueOf(number.get()));
                } else if (setting instanceof ChoiceSetting choice) {
                    map.put(id + "." + setting.getId(), String.valueOf(choice.get()));
                } else if (setting instanceof ColorSetting color) {
                    map.put(id + "." + setting.getId(), String.format("%08X", color.get()));
                }
            }
            if (module instanceof HudWidget widget) {
                map.put(id + ".x", String.valueOf(widget.getRawX()));
                map.put(id + ".y", String.valueOf(widget.getRawY()));
                map.put(id + ".scale", String.valueOf(widget.getScale()));
            }
        }
        return map;
    }

    /** Ustawia funkcje wedlug mapy (brakujace klucze zostaja bez zmian). */
    public static void apply(ModuleManager manager, Map<String, String> props) {
        for (Module module : manager.getModules()) {
            String id = module.getId();
            String enabled = props.get(id + ".enabled");
            if (enabled != null) {
                module.setEnabled(Boolean.parseBoolean(enabled));
            }
            for (Setting setting : module.getSettings()) {
                String value = props.get(id + "." + setting.getId());
                if (value == null) {
                    continue;
                }
                try {
                    if (setting instanceof BoolSetting bool) {
                        bool.set(Boolean.parseBoolean(value));
                    } else if (setting instanceof NumberSetting number) {
                        number.set(Integer.parseInt(value.trim()));
                    } else if (setting instanceof ChoiceSetting choice) {
                        choice.set(Integer.parseInt(value.trim()));
                    } else if (setting instanceof ColorSetting color) {
                        color.set((int) Long.parseLong(value.trim(), 16));
                    }
                } catch (NumberFormatException ignored) {
                    // zostaje poprzednia wartosc
                }
            }
            if (module instanceof HudWidget widget) {
                try {
                    int x = Integer.parseInt(props.getOrDefault(id + ".x", String.valueOf(widget.getRawX())));
                    int y = Integer.parseInt(props.getOrDefault(id + ".y", String.valueOf(widget.getRawY())));
                    widget.setPosition(x, y);
                    widget.setScale(Float.parseFloat(props.getOrDefault(id + ".scale", String.valueOf(widget.getScale()))));
                } catch (NumberFormatException ignored) {
                    // zostaja poprzednie wartosci
                }
            }
        }
    }

    /** Wczytuje zapisane klawisze funkcji (po ich utworzeniu). */
    public static void loadKeys() {
        Properties props = new Properties();
        try (var in = java.nio.file.Files.newInputStream(file())) {
            props.load(in);
        } catch (Exception ignored) {
            return;
        }
        for (var e : NenkoClient.EXTRA_KEYS.entrySet()) {
            String v = props.getProperty("bind." + e.getKey());
            if (v != null) {
                try {
                    e.getValue().setKey(com.mojang.blaze3d.platform.InputConstants.getKey(v));
                } catch (Exception ignored) {
                    // zly zapis - zostaje domyslny klawisz
                }
            }
        }
        for (var e : NenkoClient.EXTRA_KEYS.entrySet()) {
            KeyCombos.load(e.getValue(), props.getProperty("combo." + e.getKey()));
        }
        KeyCombos.load(NenkoClient.OPEN_GUI_KEY, props.getProperty("combo.open_gui"));
        net.minecraft.client.KeyMapping.resetMapping();
    }

    public static void save(ModuleManager manager) {
        Properties props = new Properties();
        props.setProperty("client.language", Lang.getOverride() == null ? "auto" : Lang.getOverride().name());
        props.setProperty("client.menuanim", String.valueOf(ClientSettings.menuAnimations));
        props.setProperty("client.mic", ClientSettings.micDevice);
        props.setProperty("client.denoise", String.valueOf(ClientSettings.noiseSuppression));
        props.setProperty("client.ptt", String.valueOf(ClientSettings.pushToTalk));
        props.setProperty("client.hiderequests", String.valueOf(ClientSettings.hideFriendRequests));
        props.setProperty("client.dnd", String.valueOf(ClientSettings.dnd));
        props.setProperty("client.bgloading", String.valueOf(ClientSettings.backgroundLoading));
        props.setProperty("client.packsabove", ClientSettings.packsAboveServer);
        props.setProperty("client.norotation", String.valueOf(ClientSettings.noTextureRotation));
        props.setProperty("client.distlimits", String.valueOf(ClientSettings.distanceLimits));
        props.setProperty("client.shotmanager", String.valueOf(ClientSettings.screenshotManager));
        props.setProperty("client.borderless", String.valueOf(ClientSettings.borderless));
        props.setProperty("client.srvprev", String.valueOf(ClientSettings.serverPreview));
        props.setProperty("client.nmenu", String.valueOf(ClientSettings.nenkoMenu));
        props.setProperty("client.npause", String.valueOf(ClientSettings.nenkoPause));
        props.setProperty("client.cape", String.valueOf(ClientSettings.capeOn));
        props.setProperty("client.emoteslots", String.join(",", ClientSettings.emoteSlots));
        props.setProperty("client.menupause", String.valueOf(ClientSettings.pauseInMenus));
        props.setProperty("client.mcfont", String.valueOf(ClientSettings.minecraftFont));
        props.setProperty("client.blacktheme", String.valueOf(ClientSettings.blackTheme));
        props.setProperty("client.share", String.valueOf(ClientSettings.shareSettings));
        for (var e : NenkoClient.EXTRA_KEYS.entrySet()) {
            props.setProperty("bind." + e.getKey(), e.getValue().saveString());
            String combo = KeyCombos.save(e.getValue());
            if (combo != null) {
                props.setProperty("combo." + e.getKey(), combo);
            }
        }
        if (NenkoClient.OPEN_GUI_KEY != null) {
            String combo = KeyCombos.save(NenkoClient.OPEN_GUI_KEY);
            if (combo != null) {
                props.setProperty("combo.open_gui", combo);
            }
        }
        props.setProperty("client.dynfps", String.valueOf(ClientSettings.dynamicFps));
        props.setProperty("client.dynfps.inactive", String.valueOf(ClientSettings.dynFpsInactive));
        props.setProperty("client.dynfps.min", String.valueOf(ClientSettings.dynFpsMinimized));
        for (Map.Entry<String, String> e : snapshot(manager).entrySet()) {
            props.setProperty(e.getKey(), e.getValue());
        }
        try (OutputStream out = Files.newOutputStream(file())) {
            props.store(out, "Nenko Client");
        } catch (IOException e) {
            NenkoClient.LOGGER.warn("Nie udalo sie zapisac ustawien", e);
        }
        Profiles.onSaved();
        SettingsShare.export();
    }

    private static int clampFps(String value, int fallback) {
        try {
            return Math.max(1, Math.min(240, Integer.parseInt(value.trim())));
        } catch (Exception e) {
            return fallback;
        }
    }
}
