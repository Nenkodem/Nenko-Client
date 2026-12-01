package pl.nenko.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Pojedyncza funkcja klienta (element HUD albo np. zoom). */
public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    private final String id;
    private final String name;
    private final ItemStack icon;
    private boolean enabled;

    protected Module(String id, String name, Item iconItem, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.icon = new ItemStack(iconItem);
        this.enabled = enabledByDefault;
    }

    /** Stala nazwa uzywana w pliku konfiguracji. */
    public String getId() {
        return id;
    }

    /** Nazwa pokazywana w menu. */
    public String getName() {
        return name;
    }

    /** Ikona (przedmiot z Minecrafta) pokazywana w menu. */
    public ItemStack getIcon() {
        return icon;
    }

    public boolean isEnabled() {
        return enabled;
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
