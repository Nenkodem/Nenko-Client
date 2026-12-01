package pl.nenko.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class Module {
    protected static final Minecraft mc = Minecraft.getInstance();

    private final String name;
    private final String description;
    private boolean enabled;

    protected Module(String name, String description, boolean enabledByDefault) {
        this.name = name;
        this.description = description;
        this.enabled = enabledByDefault;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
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

    /** Wywolywane przy rysowaniu HUD, tylko gdy modul jest wlaczony. */
    public void onHud(GuiGraphics graphics) {
    }

    public void onEnable() {
    }

    public void onDisable() {
    }
}
