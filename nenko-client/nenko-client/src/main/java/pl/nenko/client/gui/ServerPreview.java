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

    /** Pod polem adresu, a gdy przy duzym GUI nie ma miejsca do przyciskow, nad nim (nad podpisem pola). */
    private static int previewY(Screen screen, EditBox box) {
        int bottom = box.getY() + box.getHeight();
        int limit = screen.height;
        for (var child : screen.children()) {
            if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget && widget.getY() >= bottom) {
                limit = Math.min(limit, widget.getY());
            }
        }
        int gap = limit - bottom;
        if (gap >= H + 4) {
            return bottom + Math.min(22, gap - H - 2);
        }
        return Math.max(2, box.getY() - 20 - H);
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

        // uklad 1:1 jak wpis na liscie serwerow: wiersz 305 px, wysrodkowany, bez ramki
        int w = 305;
        int x = (screen.width - w) / 2;
        int y = previewY(screen, box);
        Font font = mc.font;

        // ikona 32x32
        if (icon != null) {
            ChatImages.draw(g, icon, x, y, 32, 32);
        } else {
            g.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/misc/unknown_server.png"),
                    x, y, 0f, 0f, 32, 32, 64, 64);
        }

        // nazwa = wpisane IP
        NenkoFont.draw(g, font, addr, x + 35, y + 1, 0xFFFFFFFF);

        // opis serwera (2 linie) albo stan
        Component line = switch (state) {
            case PINGING -> Component.literal(Lang.t("Pinging...")).withStyle(ChatFormatting.GRAY);
            case FAILED -> Component.literal(Lang.t("Can't connect to server")).withStyle(ChatFormatting.DARK_RED);
            default -> motd;
        };
        List<FormattedCharSequence> lines = NenkoFont.split(font, line, w - 32 - 2);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            NenkoFont.draw(g, font, lines.get(i), x + 35, y + 12 + 9 * i, 0xFF808080);
        }

        // gracze i slupki pingu po prawej
        if (state == State.OK) {
            Component players = Component.literal(Integer.toString(online)).withStyle(ChatFormatting.GRAY)
                    .append(Component.literal("/").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.literal(Integer.toString(max)).withStyle(ChatFormatting.GRAY));
            NenkoFont.draw(g, font, players, x + w - NenkoFont.width(font, players) - 15 - 2, y + 1, 0xFF808080);
        }
        String sprite;
        if (state == State.FAILED) {
            sprite = "server_list/unreachable";
        } else if (state == State.PINGING) {
            int frame = (int) ((System.currentTimeMillis() / 100L) & 7L);
            if (frame > 4) {
                frame = 8 - frame;
            }
            sprite = "server_list/pinging_" + (frame + 1);
        } else {
            int level = ms < 150 ? 5 : ms < 300 ? 4 : ms < 600 ? 3 : ms < 1000 ? 2 : 1;
            sprite = "server_list/ping_" + level;
        }
        g.blitSprite(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace(sprite), x + w - 15, y, 10, 8);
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
