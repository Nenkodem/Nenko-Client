package pl.nenko.client.module;

import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pojedyncza funkcja klienta (element HUD albo np. zoom). */
public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    private final String id;
    private final String name;
    private final List<Setting> settings = new ArrayList<>();
    private boolean enabled;
    private boolean blocked;

    protected Module(String id, String name, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.enabled = enabledByDefault;
    }

    /** Stala nazwa uzywana w pliku konfiguracji i do wyboru ikony. */
    public String getId() {
        return id;
    }

    /** Nazwa pokazywana w menu. */
    public String getName() {
        return pl.nenko.client.Lang.tr("module." + id, name);
    }

    /** Dodaje ustawienie funkcji (pokaze sie po kliknieciu w kafelek). */
    protected <T extends Setting> T addSetting(T setting) {
        settings.add(setting);
        return setting;
    }

    public List<Setting> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    /** Czy funkcja dziala: wlaczona przez gracza i niewylaczona przez serwer. */
    public boolean isEnabled() {
        return enabled && !blocked;
    }

    /** Ustawienie gracza (przelacznik), niezalezne od blokady serwera. */
    public boolean isEnabledRaw() {
        return enabled;
    }

    public boolean isBlocked() {
        return blocked;
    }

    /** Blokada przez serwer: funkcja przestaje dzialac, a ustawienie gracza zostaje nietkniete. */
    public void setBlocked(boolean blocked) {
        if (this.blocked == blocked) {
            return;
        }
        boolean before = isEnabled();
        this.blocked = blocked;
        boolean after = isEnabled();
        if (before && !after) {
            onDisable();
        } else if (!before && after) {
            onEnable();
        }
    }

    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }
        this.enabled = enabled;
        if (enabled) {
            onEnable();
        } else {
            onDisable();
        }
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    /** Wywolywane co tick (20x na sekunde), tylko gdy modul jest wlaczony. */
    public void onTick() {
    }

    public void onEnable() {
    }

    public void onDisable() {
    }
}
