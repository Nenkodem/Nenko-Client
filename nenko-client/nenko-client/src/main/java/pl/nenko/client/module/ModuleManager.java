package pl.nenko.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import pl.nenko.client.module.impl.ArmorHudWidget;
import pl.nenko.client.module.impl.ChatModule;
import pl.nenko.client.module.impl.ComboWidget;
import pl.nenko.client.module.impl.WaypointModule;
import pl.nenko.client.module.impl.EffectTimerWidget;
import pl.nenko.client.module.impl.CpsWidget;
import pl.nenko.client.module.impl.FreelookModule;
import pl.nenko.client.module.impl.FullbrightModule;
import pl.nenko.client.module.impl.KeystrokesWidget;
import pl.nenko.client.module.impl.NametagModule;
import pl.nenko.client.module.impl.SaturationModule;
import pl.nenko.client.module.impl.TextWidget;
import pl.nenko.client.module.impl.TntTimerModule;
import pl.nenko.client.module.impl.ZoomModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final List<HudWidget> widgets = new ArrayList<>();

    public ModuleManager() {
        // elementy HUD (kazdy osobno); domyslne pozycje, mozna je zmienic w edytorze HUD
        add(new TextWidget("fps", "FPS", false, 6, 6,
                () -> Minecraft.getInstance().getFps() + " FPS").withTemplate("000 FPS"));
        add(new CpsWidget(6, 26));
        add(new pl.nenko.client.module.impl.PingWidget(6, 46, ModuleManager::getPing));
        add(new ComboWidget(6, 66));
        add(new ArmorHudWidget());
        add(new EffectTimerWidget(10000, 1));
        add(new KeystrokesWidget(10000, 6)); // duza wartosc x = prawa krawedz ekranu

        // pozostale funkcje
        add(new ZoomModule());
        add(new FreelookModule());
        add(new FullbrightModule());
        add(new SaturationModule());
        add(new pl.nenko.client.module.impl.ContainerTooltipModule());
        add(new NametagModule());
        add(new pl.nenko.client.module.impl.CrosshairModule());
        add(new TntTimerModule());
        add(new ChatModule());
        add(new pl.nenko.client.module.impl.TabModule());
        add(new pl.nenko.client.module.impl.ReconnectModule());
        add(new WaypointModule());
        add(new pl.nenko.client.module.impl.ReplayModule());
    }

    private void add(Module module) {
        modules.add(module);
        if (module instanceof HudWidget widget) {
            widgets.add(widget);
        }
    }

    private static int getPing() {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null || mc.player == null) {
            return 0;
        }
        PlayerInfo info = connection.getPlayerInfo(mc.player.getUUID());
        return info == null ? 0 : info.getLatency();
    }

    public List<Module> getModules() {
        return Collections.unmodifiableList(modules);
    }

    public List<HudWidget> getWidgets() {
        return Collections.unmodifiableList(widgets);
    }

    public void tick() {
        for (Module module : modules) {
            if (module.isEnabled()) {
                module.onTick();
            }
        }
    }

    /** Elementy dorysowane do vanillowego HUD (pasek glodu): w skali gracza, nie w stalej skali Nenko. */
    public void renderVanillaHud(GuiGraphics graphics) {
        SaturationModule.renderHeld(graphics);
        for (Module module : modules) {
            if (module instanceof SaturationModule saturation && saturation.isEnabled()) {
                saturation.render(graphics);
            }
        }
    }

    public void renderHud(GuiGraphics graphics) {
        for (HudWidget widget : widgets) {
            if (widget.isEnabled() && widget.shouldRender()) {
                widget.draw(graphics);
            }

        }
        for (Module module : modules) {
            if (module instanceof WaypointModule waypoints) {
                waypoints.renderWorld(graphics);
            }
        }
    }
}
