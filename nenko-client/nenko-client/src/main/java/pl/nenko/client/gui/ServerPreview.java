package pl.nenko.client.gui;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.client.gui.Font;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import com.mojang.blaze3d.platform.NativeImage;
import pl.nenko.client.Lang;
import pl.nenko.client.ServerRules;

import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.List;

/** Podglad serwera pod polem adresu w Direct Connection (ikona, MOTD, gracze, ping), jak na liscie serwerow. */
public final class ServerPreview {
    private static final long DELAY_MS = 600;
    private static final int H = 36;

    private static String addr = "";
    private static long changedAt;
    private static boolean started;
    private static int gen;
    private static State state = State.IDLE;
    private static Component motd = Component.empty();
    private static int online;
    private static int max;
    private static long ms;
    private static ChatImages.Tex icon;
    private static ChatImages.Tex pendingIcon;

    private enum State { IDLE, PINGING, OK, FAILED }

    private ServerPreview() {
    }

    public static void attach(Screen screen) {
        reset();
        ScreenEvents.afterRender(screen).register((s, graphics, mouseX, mouseY, delta) -> render(s, graphics));
        ScreenEvents.remove(screen).register(s -> reset());
    }

    private static void reset() {
        gen++;
        addr = "";
        started = false;
        state = State.IDLE;
        releaseIcon();
    }

    private static void releaseIcon() {
        if (icon != null) {
            Minecraft.getInstance().getTextureManager().release(icon.id());
            icon = null;
        }
    }

    private static EditBox findBox(Screen screen) {
        for (var child : screen.children()) {
            if (child instanceof EditBox box) {
                return box;
            }
        }
        return null;
    }

    private static void render(Screen screen, GuiGraphics g) {
        EditBox box = findBox(screen);
        if (box == null || !pl.nenko.client.ClientSettings.serverPreview) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        String text = box.getValue().trim();
        long now = System.currentTimeMillis();
        if (!text.equals(addr)) {
            gen++;
            addr = text;
            changedAt = now;
            started = false;
            state = State.IDLE;
            releaseIcon();
        }
        if (addr.isEmpty() || !ServerAddress.isValidAddress(addr)) {
            return;
        }
        if (!started && now - changedAt > DELAY_MS) {
            started = true;
            state = State.PINGING;
            startPing(mc, addr, gen);
        }
        if (state == State.IDLE) {
            return;
        }

        int x = box.getX();
        int y = box.getY() + box.getHeight() + 22;
        int w = box.getWidth();
        Font font = mc.font;
        g.fill(x, y, x + w, y + H, 0x66000000);
        g.fill(x, y, x + w, y + 1, 0xFF555555);
        g.fill(x, y + H - 1, x + w, y + H, 0xFF555555);
        g.fill(x, y, x + 1, y + H, 0xFF555555);
        g.fill(x + w - 1, y, x + w, y + H, 0xFF555555);

        // ikona: faviconu serwera albo domyslna
        if (icon != null) {
            ChatImages.draw(g, icon, x + 2, y + 2, 32, 32);
        } else {
            g.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/misc/unknown_server.png"),
                    x + 2, y + 2, 0f, 0f, 32, 32, 32, 32, 32, 32);
        }

        // prawa strona: gracze i ping
        int rightW = 0;
        if (state == State.OK) {
            String players = online + "/" + max;
            int pw = font.width(players);
            g.drawString(font, players, x + w - 4 - pw, y + 3, 0xFFAAAAAA);
            String pingText = ms + " ms";
            int color = ms < 150 ? 0xFF55FF55 : ms < 300 ? 0xFFFFFF55 : 0xFFFF5555;
            int tw = font.width(pingText);
            g.drawString(font, pingText, x + w - 4 - tw, y + 14, color);
            rightW = Math.max(pw, tw) + 6;
        }

        // nazwa = wpisane IP
        g.drawString(font, Ui.ellipsize(font, addr, w - 38 - rightW - 2), x + 38, y + 3, 0xFFFFFFFF);

        // opis serwera (2 linie) albo stan
        Component line = switch (state) {
            case PINGING -> Component.literal(Lang.t("Pinging...")).withStyle(ChatFormatting.GRAY);
            case FAILED -> Component.literal(Lang.t("Can't connect to server")).withStyle(ChatFormatting.DARK_RED);
            default -> motd;
        };
        List<FormattedCharSequence> lines = font.split(line, w - 38 - 4);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            g.drawString(font, lines.get(i), x + 38, y + 14 + i * 11, 0xFFAAAAAA);
        }
    }

    private static void startPing(Minecraft mc, String address, int myGen) {
        Thread thread = new Thread(() -> {
            try {
                ServerRules.Ping ping = ServerRules.ping(address);
                JsonObject json = ping.json();
                Component parsed = parseMotd(json);
                int on = 0;
                int mx = 0;
                if (json.has("players") && json.get("players").isJsonObject()) {
                    JsonObject pl = json.getAsJsonObject("players");
                    on = pl.has("online") ? pl.get("online").getAsInt() : 0;
                    mx = pl.has("max") ? pl.get("max").getAsInt() : 0;
                }
                NativeImage image = null;
                if (json.has("favicon") && json.get("favicon").isJsonPrimitive()) {
                    String fav = json.get("favicon").getAsString();
                    int comma = fav.indexOf(',');
                    if (fav.startsWith("data:image/png") && comma > 0) {
                        try {
                            image = NativeImage.read(new ByteArrayInputStream(Base64.getDecoder().decode(
                                    fav.substring(comma + 1).replaceAll("\\s", ""))));
                        } catch (Exception ignored) {
                            image = null;
                        }
                    }
                }
                int fo = on;
                int fm = mx;
                NativeImage fi = image;
                mc.execute(() -> {
                    if (myGen != gen) {
                        if (fi != null) {
                            fi.close();
                        }
                        return;
                    }
                    motd = parsed;
                    online = fo;
                    max = fm;
                    ms = ping.ms();
                    if (fi != null) {
                        icon = ChatImages.register("srvprev_" + myGen, fi);
                    }
                    state = State.OK;
                });
            } catch (Exception e) {
                mc.execute(() -> {
                    if (myGen == gen) {
                        state = State.FAILED;
                    }
                });
            }
        }, "nenko-server-preview");
        thread.setDaemon(true);
        thread.start();
    }

    private static Component parseMotd(JsonObject json) {
        if (!json.has("description")) {
            return Component.empty();
        }
        try {
            return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, json.get("description")).result()
                    .orElseGet(() -> Component.literal(ServerRules.flattenText(json.get("description"))));
        } catch (Exception e) {
            return Component.literal(ServerRules.flattenText(json.get("description")));
        }
    }
}
