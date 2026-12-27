package pl.nenko.client.gui;

import pl.nenko.client.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.CallManager;
import pl.nenko.client.Compat;
import pl.nenko.client.LocalView;
import pl.nenko.client.Theme;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Okno rozmowy. Rozmowa zaczyna sie w duzym oknie (FaceTime: obraz rozmowcy, glosowa: duza karta z glowa),
 * klikniecie malego okna powiększa je, a przycisk (albo klawisz) zmniejsza. Male okno mozna przesuwac.
 * Ikony pojawiaja sie po najechaniu kursorem; wyciszenie mikrofonu / rozmowy widac zawsze. Mowiacy rozmowca ma
 * zielony pierscien. Obsluga myszki przez GLFW, wiec nie zalezy od wersji Minecrafta.
 */
public final class CallUi {
    private static final int BG = 0xFF101714;
    private static final int GREEN = 0xFF3DDC84;
    private static final int SMALL_VW = 208;
    private static final int SMALL_VH = 117;
    private static final int CARD_W = 100;
    private static final int CARD_H = 86;

    private enum Mode { CARD, SMALL_VIDEO, BIG_VIDEO, BIG_VOICE }

    private static int posX = Integer.MIN_VALUE;
    private static int posY = 6;
    private static boolean loaded;
    private static boolean dragging;
    private static boolean dragMoved;
    private static int dragDX;
    private static int dragDY;
    private static double downX;
    private static double downY;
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

    // ---------- uklad ----------

    private static boolean visible() {
        CallManager.State s = CallManager.state();
        return s != CallManager.State.IDLE && !CallManager.silent();
    }

    private static boolean wantBig(Minecraft mc) {
        return !CallManager.isMinimized() && !(mc.screen instanceof FriendsScreen);
    }

    private static Mode mode(Minecraft mc) {
        if (CallManager.state() != CallManager.State.ACTIVE) {
            return Mode.CARD;
        }
        boolean big = wantBig(mc);
        if (CallManager.isVideo()) {
            return big ? Mode.BIG_VIDEO : Mode.SMALL_VIDEO;
        }
        return big ? Mode.BIG_VOICE : Mode.CARD;
    }

    private static int bigVideoW(int gw, int gh) {
        return Math.max(160, Math.min((int) (gw * 0.75), (int) (gh * 0.75 * 16 / 9)));
    }

    /** Szerokosc obrazu rozmowcy w pikselach GUI (do skalowania odbieranych klatek). */
    public static int videoW() {
        Minecraft mc = Minecraft.getInstance();
        if (mode(mc) == Mode.BIG_VIDEO) {
            return bigVideoW(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
        return SMALL_VW;
    }

    public static int videoH() {
        return videoW() * 9 / 16;
    }

    private static int[] rect(Minecraft mc, int gw, int gh) {
        if (!loaded) {
            load();
        }
        Mode m = mode(mc);
        int w;
        int h;
        switch (m) {
            case BIG_VIDEO -> {
                w = bigVideoW(gw, gh);
                h = w * 9 / 16;
            }
            case BIG_VOICE -> {
                w = Math.min(300, gw - 20);
                h = 170;
            }
            case SMALL_VIDEO -> {
                w = SMALL_VW;
                h = SMALL_VH;
            }
            default -> {
                w = CARD_W;
                h = CARD_H;
            }
        }
        int x;
        int y;
        if (m == Mode.BIG_VIDEO || m == Mode.BIG_VOICE) {
            x = (gw - w) / 2;
            y = (gh - h) / 2;
        } else {
            x = posX == Integer.MIN_VALUE ? (gw - w) / 2 : Math.max(0, Math.min(gw - w, posX));
            y = Math.max(0, Math.min(gh - h, posY));
        }
        return new int[] {x, y, w, h};
    }

    // ---------- przyciski ----------

    private static List<String> buttons() {
        List<String> b = new ArrayList<>();
        switch (CallManager.state()) {
            case ACTIVE -> {
                b.add("mic");
                b.add("deaf");
                if (CallManager.isVideo()) {
                    b.add("cam");
                }
                b.add("size");
                b.add("hang");
            }
            case INCOMING -> {
                b.add("accept");
                b.add("hang");
            }
            default -> b.add("hang");
        }
        return b;
    }

    private static String iconOf(String id, Minecraft mc) {
        return switch (id) {
            case "mic" -> CallManager.isMuted() ? "micoff" : "mic";
            case "deaf" -> CallManager.isDeafened() ? "speakeroff" : "speaker";
            case "cam" -> CallManager.isCameraOff() ? "videooff" : "video";
            case "size" -> wantBig(mc) ? "down" : "up";
            case "accept" -> "accept";
            default -> "hangup";
        };
    }

    private static int btnW(Mode m) {
        return switch (m) {
            case CARD -> 16;
            case SMALL_VIDEO -> 20;
            default -> 28;
        };
    }

    private static int btnH(Mode m) {
        return switch (m) {
            case CARD -> 14;
            case SMALL_VIDEO -> 16;
            default -> 20;
        };
    }

    private static int btnGap(Mode m) {
        return m == Mode.CARD ? 2 : m == Mode.SMALL_VIDEO ? 4 : 6;
    }

    private static int btnX(Mode m, int[] r, int n, int i) {
        int total = n * btnW(m) + (n - 1) * btnGap(m);
        return r[0] + (r[2] - total) / 2 + i * (btnW(m) + btnGap(m));
    }

    private static int btnY(Mode m, int[] r) {
        return r[1] + r[3] - btnH(m) - (m == Mode.CARD ? 4 : m == Mode.SMALL_VIDEO ? 4 : 10);
    }

    private static void press(String id) {
        switch (id) {
            case "mic" -> CallManager.toggleMute();
            case "deaf" -> CallManager.toggleDeafen();
            case "cam" -> CallManager.toggleCamera();
            case "size" -> CallManager.toggleMinimized();
            case "accept" -> CallManager.accept();
            default -> CallManager.end();
        }
    }

    // ---------- myszka ----------

    public static void tick(Minecraft mc) {
        if (!visible() || mc.screen == null) {
            dragging = false;
            mouseWas = false;
            return;
        }
        long handle = Compat.windowHandle(mc.getWindow());
        boolean down = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        // okienko rysuje sie w stalej wielkosci (FixedScale), wiec klikniecie liczymy w tych samych jednostkach
        int gw = (int) Math.ceil(mc.getWindow().getWidth() / FixedScale.TARGET);
        int gh = (int) Math.ceil(mc.getWindow().getHeight() / FixedScale.TARGET);
        double mx = mc.mouseHandler.xpos() * gw / (double) mc.getWindow().getScreenWidth();
        double my = mc.mouseHandler.ypos() * gh / (double) mc.getWindow().getScreenHeight();
        Mode m = mode(mc);
        int[] r = rect(mc, gw, gh);
        if (down && !mouseWas && Ui.inRect(mx, my, r[0], r[1], r[2], r[3])) {
            List<String> b = buttons();
            boolean hit = false;
            for (int i = 0; i < b.size(); i++) {
                if (Ui.inRect(mx, my, btnX(m, r, b.size(), i), btnY(m, r), btnW(m), btnH(m))) {
                    press(b.get(i));
                    hit = true;
                    break;
                }
            }
            if (!hit && m != Mode.BIG_VIDEO && m != Mode.BIG_VOICE) {
                dragging = true;
                dragMoved = false;
                downX = mx;
                downY = my;
                dragDX = (int) mx - r[0];
                dragDY = (int) my - r[1];
            }
        }
        if (dragging && down) {
            if (Math.abs(mx - downX) + Math.abs(my - downY) > 3) {
                dragMoved = true;
            }
            if (dragMoved) {
                posX = (int) mx - dragDX;
                posY = (int) my - dragDY;
            }
        }
        if (dragging && !down) {
            dragging = false;
            if (dragMoved) {
                int[] n = rect(mc, gw, gh);
                posX = n[0];
                posY = n[1];
                save();
            } else if (CallManager.state() == CallManager.State.ACTIVE) {
                CallManager.toggleMinimized();
            }
        }
        mouseWas = down;
    }

    // ---------- rysowanie ----------

    private static void rrect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            int inset = inset(r, i);
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
        g.fill(x, y + r, x + w, y + h - r, color);
    }

    /** Domalowuje tlem naroza kwadratu, zeby kwadrat (np. glowa) mial zaokraglone rogi. */
    private static void mask(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            int inset = inset(r, i);
            if (inset > 0) {
                g.fill(x, y + i, x + inset, y + i + 1, color);
                g.fill(x + w - inset, y + i, x + w, y + i + 1, color);
                g.fill(x, y + h - 1 - i, x + inset, y + h - i, color);
                g.fill(x + w - inset, y + h - 1 - i, x + w, y + h - i, color);
            }
        }
    }

    private static int inset(int r, int i) {
        double d = r - i - 0.5;
        return r - (int) Math.round(Math.sqrt(Math.max(0, r * r - d * d)));
    }

    /** Glowa gracza z zaokraglonymi rogami; gdy mowi - zielony pierscien (i delikatna poswiata). */
    private static void avatar(GuiGraphics g, int x, int y, int size, boolean speaking) {
        int r = Math.max(3, size / 6);
        if (speaking) {
            rrect(g, x - 5, y - 5, size + 10, size + 10, r + 5, 0x443DDC84);
            rrect(g, x - 3, y - 3, size + 6, size + 6, r + 3, GREEN);
            rrect(g, x - 1, y - 1, size + 2, size + 2, r + 1, BG);
        }
        ChatImages.head(g, CallManager.peerUuid(), CallManager.peerName(), x, y, size);
        mask(g, x, y, size, size, r, speaking ? BG : BG);
    }

    private static String clock() {
        long s = CallManager.seconds();
        return String.format("%d:%02d", s / 60, s % 60);
    }

    private static void centered(GuiGraphics g, Minecraft mc, String text, int cx, int y, int color) {
        NenkoFont.draw(g, mc.font, text, cx - NenkoFont.width(mc.font, text) / 2, y, color);
    }

    private static void indicators(GuiGraphics g, boolean mine, int x, int y, int size) {
        boolean m = mine ? CallManager.isMuted() : CallManager.peerMuted();
        boolean d = mine ? CallManager.isDeafened() : CallManager.peerDeafened();
        int ix = x;
        if (d) {
            PixelIcons.draw(g, "speakeroff", ix, y, size, true);
            ix += size + 1;
        }
        if (m && !d) {
            PixelIcons.draw(g, "micoff", ix, y, size, true);
        }
    }

    public static void render(GuiGraphics g) {
        if (!visible()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        int gw = g.guiWidth();
        int gh = g.guiHeight();
        Mode m = mode(mc);
        int[] r = rect(mc, gw, gh);
        int x = r[0];
        int y = r[1];
        int w = r[2];
        int h = r[3];
        CallManager.State state = CallManager.state();
        boolean active = state == CallManager.State.ACTIVE;
        double mx = -1;
        double my = -1;
        if (mc.screen != null) {
            mx = mc.mouseHandler.xpos() * gw / (double) mc.getWindow().getScreenWidth();
            my = mc.mouseHandler.ypos() * gh / (double) mc.getWindow().getScreenHeight();
        }
        boolean hovered = Ui.inRect(mx, my, x, y, w, h);
        boolean speaking = active && CallManager.receivingVoice() && !CallManager.peerMuted();
        boolean showButtons = !active || hovered;
        Compat.nextStratum(g);

        boolean videoWindow = m == Mode.BIG_VIDEO || m == Mode.SMALL_VIDEO;
        if (videoWindow) {
            drawVideo(g, mc, x, y, w, h, speaking);
            if (hovered) {
                g.fill(x, y + h - btnH(m) - 14, x + w, y + h, 0x99000000);
                NenkoFont.draw(g, mc.font, Ui.ellipsize(mc.font, CallManager.peerName(), w - 60), x + 6, y + 5, Theme.TEXT);
                String c = clock();
                NenkoFont.draw(g, mc.font, c, x + w - 6 - NenkoFont.width(mc.font, c), y + 5, Theme.ACCENT);
            }
        } else {
            rrect(g, x, y, w, h, 5, 0x55FFFFFF);
            rrect(g, x + 1, y + 1, w - 2, h - 2, 4, BG);
            boolean big = m == Mode.BIG_VOICE;
            int size = big ? 72 : 40;
            int ay = y + (big ? 18 : 9);
            avatar(g, x + (w - size) / 2, ay, size, speaking);
            String name = Ui.ellipsize(mc.font, CallManager.peerName(), w - 10);
            int ny = ay + size + (big ? 10 : 6);
            centered(g, mc, name, x + w / 2, ny, Theme.TEXT);
            if (!showButtons || big) {
                String sub = switch (state) {
                    case INCOMING -> CallManager.isVideo() ? Lang.t("FaceTime...") : Lang.t("Voice call...");
                    case OUTGOING -> "Calling...";
                    default -> clock();
                };
                if (!(big && showButtons)) {
                    centered(g, mc, sub, x + w / 2, ny + 12, Theme.MUTED);
                } else {
                    centered(g, mc, clock(), x + w / 2, ny + 12, Theme.MUTED);
                }
            }
            indicators(g, false, x + w - 14, y + 4, 10);
        }
        if (active) {
            indicators(g, true, x + 4, y + h - 14, 10);
        }

        if (showButtons) {
            List<String> b = buttons();
            for (int i = 0; i < b.size(); i++) {
                int bx = btnX(m, r, b.size(), i);
                int by = btnY(m, r);
                PixelIcons.button(g, bx, by, btnW(m), btnH(m), iconOf(b.get(i), mc),
                        Ui.inRect(mx, my, bx, by, btnW(m), btnH(m)), true);
            }
        }
    }

    private static void drawVideo(GuiGraphics g, Minecraft mc, int x, int y, int w, int h, boolean speaking) {
        g.fill(x, y, x + w, y + h, 0xFF0B0F0D);
        if (CallManager.peerCameraOff()) {
            int size = h > 150 ? 72 : 40;
            avatar(g, x + (w - size) / 2, y + (h - size) / 2 - 6, size, false);
            centered(g, mc, Ui.ellipsize(mc.font, CallManager.peerName(), w - 10), x + w / 2,
                    y + (h - size) / 2 + size, Theme.TEXT);
        } else if (LocalView.hasFrame()) {
            LocalView.draw(g, x, y, w, h);
        } else if (CallManager.hasRemoteFrame()) {
            int tw = CallManager.remoteW();
            int th = CallManager.remoteH();
            g.blit(RenderPipelines.GUI_TEXTURED, CallManager.remoteId(), x, y, 0f, 0f, w, h, tw, th, tw, th);
        } else {
            centered(g, mc, Lang.t("Waiting for video..."), x + w / 2, y + h / 2 - 4, Theme.MUTED);
        }
        if (speaking) {
            g.fill(x, y, x + w, y + 2, GREEN);
            g.fill(x, y + h - 2, x + w, y + h, GREEN);
            g.fill(x, y + 2, x + 2, y + h - 2, GREEN);
            g.fill(x + w - 2, y + 2, x + w, y + h - 2, GREEN);
        }
        indicators(g, false, x + w - 16, y + 4, 12);
    }
}
