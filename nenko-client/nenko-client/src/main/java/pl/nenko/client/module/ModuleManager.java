package pl.nenko.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import pl.nenko.client.module.impl.CpsWidget;
import pl.nenko.client.module.impl.FreelookModule;
import pl.nenko.client.module.impl.FullbrightModule;
import pl.nenko.client.module.impl.KeystrokesWidget;
import pl.nenko.client.module.impl.FoodInfoModule;
import pl.nenko.client.module.impl.NametagModule;
import pl.nenko.client.module.impl.SaturationModule;
import pl.nenko.client.module.impl.TextWidget;
import pl.nenko.client.module.impl.TntTimerWidget;
import pl.nenko.client.module.impl.ZoomModule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final List<HudWidget> widgets = new ArrayList<>();

    public ModuleManager() {
        // elementy HUD (kazdy osobno); domyslne pozycje, mozna je zmienic w edytorze HUD
        add(new TextWidget("fps", "FPS", true, 6, 6,
                () -> Minecraft.getInstance().getFps() + " FPS"));
        add(new CpsWidget(6, 46));
        add(new TextWidget("ping", "Ping", true, 6, 86,
                () -> getPing() + " ms"));
        add(new TntTimerWidget(6, 126));
        add(new KeystrokesWidget(10000, 6)); // duza wartosc x = prawa krawedz ekranu

        // pozostale funkcje
        add(new ZoomModule());
        add(new FreelookModule());
        add(new FullbrightModule());
        add(new SaturationModule());
        add(new NametagModule());
        add(new FoodInfoModule());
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

    public void renderHud(GuiGraphics graphics) {
        for (HudWidget widget : widgets) {
            if (widget.isEnabled() && widget.shouldRender()) {
                widget.draw(graphics);
            }
            if (widget instanceof TntTimerWidget tnt && tnt.isEnabled()) {
                tnt.renderWorld(graphics);
            }
        }
        FoodInfoModule.renderHeld(graphics);
        for (Module module : modules) {
            if (module instanceof SaturationModule saturation && saturation.isEnabled()) {
                saturation.render(graphics);
            }
        }
    }
}
