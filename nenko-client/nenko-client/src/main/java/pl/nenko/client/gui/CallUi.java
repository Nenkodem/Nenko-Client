package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.CallManager;
import pl.nenko.client.Compat;
import pl.nenko.client.LocalView;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.Toasts;
import pl.nenko.client.Theme;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Okienko rozmowy na gorze ekranu: dzwoni / przychodzace (Accept, Decline), w trakcie (nick, czas, wyciszenie,
 * minimalizacja, zakonczenie) i podglad obrazu z FaceTime. Okienko mozna chwycic za gorny pasek i przesunac, gdy kursor
 * jest wolny (czat, ekwipunek, menu). Dziala przez odpytywanie myszki, wiec nie zalezy od wersji Minecrafta.
 */
public final class CallUi {
    private static final int BAR = 16;
    private static final int BTN_H = 18;
    private static final int VIDEO_W = 208;
    private static final int VIDEO_H = 117;

    private static int posX = Integer.MIN_VALUE;
    private static int posY = 6;
    private static boolean loaded;
    private static boolean dragging;
    private static int dragDX;
    private static int dragDY;
    private static boolean mouseWas;

    private CallUi() {
    }

    private static Path file() {
        return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("nenkoclient_call.txt");
    }

    private static void load() {
        loaded = true;
        try {
            String[] parts = Files.readString(file()).trim().split(",");
            posX = Integer.parseInt(parts[0].trim());
            posY = Integer.parseInt(parts[1].trim());
        } catch (Exception ignored) {
            // domyslna pozycja
        }
    }

    private static void save() {
        try {
            Files.writeString(file(), posX + "," + posY);
        } catch (Exception ignored) {
            // brak zapisu
        }
    }

    private static int width() {
        return CallManager.state() == CallManager.State.ACTIVE && CallManager.isVideo() && !CallManager.isMinimized()
                ? VIDEO_W : 190;
    }

    private static boolean showVideo() {
        return CallManager.state() == CallManager.State.ACTIVE && CallManager.isVideo() && !CallManager.isMinimized();
    }

    private static int height() {
        int h = BAR + 6 + BTN_H + 6;
        if (CallManager.state() == CallManager.State.ACTIVE) {
            h += 0;
        } else {
            h += 12;
        }
        return showVideo() ? h + VIDEO_H : h;
    }

    private static int x(int guiW) {
        if (posX == Integer.MIN_VALUE) {
            return (guiW - width()) / 2;
        }
        return Math.max(0, Math.min(guiW - width(), posX));
    }

    private static int y(int guiH) {
        return Math.max(0, Math.min(guiH - height(), posY));
    }

    private static int buttonCount() {
        return CallManager.state() == CallManager.State.ACTIVE ? (CallManager.isVideo() && LocalView.supported() ? 4 : 3) : CallManager.state() == CallManager.State.INCOMING ? 2 : 1;
    }

    private static String buttonIcon(int i) {
        return switch (CallManager.state()) {
            case ACTIVE -> i == 0 ? (CallManager.isMuted() ? "micoff" : "mic") : i == 1
                    ? (CallManager.isMinimized() ? "down" : "up") : i == buttonCount() - 1 ? "hangup" : "cam";
            case INCOMING -> i == 0 ? "accept" : "hangup";
            default -> "hangup";
        };
    }

    private static void press(int i) {
        switch (CallManager.state()) {
            case ACTIVE -> {
                if (i == 0) {
                    CallManager.toggleMute();
                } else if (i == 1) {
                    if (!CallManager.isVideo()) {
                        return;
                    }
                    CallManager.toggleMinimized();
                } else if (i == buttonCount() - 1) {
                    CallManager.end();
                } else {
                    LocalView.toggle();
                    Toasts.push(LocalView.enabled() ? "Local view on (same server, experimental)" : "Local view off");
                }
            }
            case INCOMING -> {
                if (i == 0) {
                    CallManager.accept();
                } else {
                    CallManager.decline();
                }
            }
            default -> CallManager.end();
        }
    }

    private static int buttonX(int x, int i) {
        int n = buttonCount();
        int bw = (width() - 16 - (n - 1) * 4) / n;
        return x + 8 + i * (bw + 4);
    }

    private static int buttonW() {
        int n = buttonCount();
        return (width() - 16 - (n - 1) * 4) / n;
    }

    private static int buttonY(int y) {
        return y + height() - BTN_H - 6;
    }

    /** Obsluga myszki, gdy jest wolny kursor (otwarty jakis ekran): przeciaganie za pasek i klikanie przyciskow. */
    public static void tick(Minecraft mc) {
        if (!loaded) {
            load();
        }
        if (CallManager.state() == CallManager.State.IDLE || mc.screen == null) {
            dragging = false;
            mouseWas = false;
            return;
        }
        long handle = Compat.windowHandle(mc.getWindow());
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        int gw = mc.getWindow().getGuiScaledWidth();
        int gh = mc.getWindow().getGuiScaledHeight();
        double mx = mc.mouseHandler.xpos() * gw / (double) mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * gh / (double) mc.getWindow().getScreenHeight();
        int x = x(gw);
        int y = y(gh);
        if (down && !mouseWas) {
            if (Ui.inRect(mx, my, x, y, width(), BAR)) {
                dragging = true;
                dragDX = (int) mx - x;
                dragDY = (int) my - y;
            } else {
                for (int i = 0; i < buttonCount(); i++) {
                    if (Ui.inRect(mx, my, buttonX(x, i), buttonY(y), buttonW(), BTN_H)) {
                        press(i);
                        break;
                    }
                }
            }
        }
        if (dragging && down) {
            posX = (int) mx - dragDX;
            posY = (int) my - dragDY;
        }
        if (dragging && !down) {
            dragging = false;
            posX = x(gw);
            posY = y(gh);
            save();
        }
        mouseWas = down;
    }

    public static void render(GuiGraphics g) {
        CallManager.State state = CallManager.state();
        if (state == CallManager.State.IDLE) {
            return;
        }
        if (!loaded) {
            load();
        }
        Minecraft mc = Minecraft.getInstance();
        int gw = g.guiWidth();
        int gh = g.guiHeight();
        int x = x(gw);
        int y = y(gh);
        int w = width();
        int h = height();
        Compat.nextStratum(g);
        Ui.draw9(g, Ui.PANEL, x, y, w, h);
        Ui.draw9(g, Ui.PANEL_O, x, y, w, h);

        String title = CallManager.peerName();
        String sub = switch (state) {
            case INCOMING -> CallManager.isVideo() ? "FaceTime..." : "Voice call...";
            case OUTGOING -> "Calling...";
            default -> String.format("%d:%02d", CallManager.seconds() / 60, CallManager.seconds() % 60);
        };
        g.drawString(mc.font, title, x + 8, y + 4, Theme.TEXT);
        g.drawString(mc.font, sub, x + w - 8 - mc.font.width(sub), y + 4, Theme.ACCENT);
        g.fill(x + 6, y + BAR, x + w - 6, y + BAR + 1, 0x33FFFFFF);
        if (state == CallManager.State.ACTIVE) {
            // kropki: lewa = Twoj mikrofon nadaje, prawa = slychac druga osobe
            int dx = x + w - 8 - mc.font.width(sub) - 22;
            g.fill(dx, y + 6, dx + 5, y + 11, CallManager.isMuted() ? 0xFFE63C3C : CallManager.sendingVoice() ? 0xFF3DDC84 : 0xFF55605A);
            g.fill(dx + 9, y + 6, dx + 14, y + 11, CallManager.receivingVoice() ? 0xFF3DDC84 : 0xFF55605A);
        }

        int cy = y + BAR + 4;
        if (state == CallManager.State.INCOMING) {
            String a = NenkoClient.CALL_ANSWER_KEY.getTranslatedKeyMessage().getString();
            String d = NenkoClient.CALL_END_KEY.getTranslatedKeyMessage().getString();
            g.drawString(mc.font, "[" + a + "] accept   [" + d + "] decline", x + 8, cy + 2, Theme.MUTED);
        } else if (state == CallManager.State.OUTGOING) {
            g.drawString(mc.font, "Waiting for answer...", x + 8, cy + 2, Theme.MUTED);
        } else if (showVideo()) {
            int vx = x + (w - VIDEO_W) / 2;
            if (LocalView.hasFrame()) {
                LocalView.draw(g, vx, cy, VIDEO_W, VIDEO_H);
            } else if (CallManager.hasRemoteFrame()) {
                int tw = CallManager.remoteW();
                int th = CallManager.remoteH();
                g.blit(RenderPipelines.GUI_TEXTURED, CallManager.remoteId(), vx, cy, 0f, 0f, VIDEO_W, VIDEO_H, tw, th, tw, th);
            } else {
                g.fill(vx, cy, vx + VIDEO_W, cy + VIDEO_H, 0xFF0B0F0D);
                g.drawString(mc.font, "Waiting for video...", vx + 50, cy + VIDEO_H / 2 - 4, Theme.MUTED);
            }
        }

        double mx = -1;
        double my = -1;
        if (mc.screen != null) {
            mx = mc.mouseHandler.xpos() * gw / (double) mc.getWindow().getScreenWidth();
            my = mc.mouseHandler.ypos() * gh / (double) mc.getWindow().getScreenHeight();
        }
        for (int i = 0; i < buttonCount(); i++) {
            boolean enabled = !(state == CallManager.State.ACTIVE && i == 1 && !CallManager.isVideo());
            if (!enabled) {
                continue;
            }
            PixelIcons.button(g, buttonX(x, i), buttonY(y), buttonW(), BTN_H, buttonIcon(i),
                    Ui.inRect(mx, my, buttonX(x, i), buttonY(y), buttonW(), BTN_H), true);
        }
    }
}
