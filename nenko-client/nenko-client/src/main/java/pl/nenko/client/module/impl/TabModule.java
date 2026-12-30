package pl.nenko.client.module.impl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import pl.nenko.client.module.BoolSetting;
import pl.nenko.client.module.Module;

/** Lista graczy (Tab): liczba ms zamiast ikony zasiegu i glowki graczy tam, gdzie serwer ich nie pokazuje. */
public class TabModule extends Module {
    private static TabModule instance;
    private final BoolSetting ping;
    private final BoolSetting colored;
    private final BoolSetting heads;

    public TabModule() {
        super("tab", "Tab", true);
        instance = this;
        ping = addSetting(new BoolSetting("ping", "Show ping in player list", true));
        colored = addSetting(new BoolSetting("colored", "Color by ping", false));
        heads = addSetting(new BoolSetting("heads", "Player heads", true));
    }

    public static boolean pingEnabled() {
        return instance != null && instance.isEnabled() && instance.ping.get();
    }

    /** Kolor liczby ms: powyzej 40 zolty, powyzej 100 pomaranczowy, powyzej 250 czerwony. */
    public static int pingColor(int ms) {
        return instance == null || !instance.colored.get() || ms <= 40 ? 0xFFFFFFFF : PingWidget.levelColor(ms);
    }

    /** Czy dorysowac glowki: wlaczone i serwer nie wstawia wlasnych do nazw na liscie. */
    public static boolean addHeads() {
        if (instance == null || !instance.isEnabled() || !instance.heads.get()) {
            return false;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) {
            return false;
        }
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (hasHead(mc.gui.getTabList().getNameForDisplay(info))) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasHead(Component text) {
        if (isHead(text)) {
            return true;
        }
        for (Component part : text.getSiblings()) {
            if (hasHead(part)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isHead(Component c) {
        return c.getContents() instanceof net.minecraft.network.chat.contents.ObjectContents o && o.contents() instanceof net.minecraft.network.chat.contents.objects.PlayerSprite;
    }
}
