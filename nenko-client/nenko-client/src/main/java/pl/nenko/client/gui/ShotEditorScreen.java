package pl.nenko.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Compat;
import pl.nenko.client.Lang;
import pl.nenko.client.NenkoNet;
import pl.nenko.client.Theme;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Edytor zrzutu ekranu: rysowanie pedzlem/gumka na zrzucie i wysylanie do wielu znajomych naraz.
 * Rysunki to lista pociagniec; gumka przywraca oryginalne piksele, wiec cofanie jest proste.
 */
public class ShotEditorScreen extends Screen {
    private static final int[] COLORS = {0xE53935, 0xFB8C00, 0xFDD835, 0x43A047, 0x1E88E5, 0x8E24AA, 0xFFFFFF, 0x000000};
    private static final int BAR_H = 18;
    private static final int PANEL_W = 150;
    private static final int ROW_H = 16;

    private static final int B_BRUSH = 1;
    private static final int B_ERASER = 2;
    private static final int B_SMALLER = 3;
    private static final int B_BIGGER = 4;
    private static final int B_UNDO = 5;
    private static final int B_CLEAR = 6;
    private static final int B_SAVE = 7;
    private static final int B_SEND = 8;
    private static final int B_CLOSE = 9;
    private static final int B_COPY = 10;
    private static final int B_COLOR = 100;

    private record Btn(int id, int x, int y, int w, String label) {
    }

    private static final class Stroke {
        final int color; // 0 = gumka
        final int radius;
        final List<float[]> points = new ArrayList<>();

        Stroke(int color, int radius) {
            this.color = color;
            this.radius = radius;
        }
    }

    private final Path file;
    private NativeImage image;
    private ChatImages.Editable editable;
    private int[] orig;
    private int imgW;
    private int imgH;
    private final List<Stroke> strokes = new ArrayList<>();
    private Stroke current;
    private boolean eraser;
    private int colorIndex;
    private int size = 2;
    private boolean dirty;
    private Path saved;
    private int savedStrokes = -1;

    private boolean sendOpen;
    private final Set<String> selected = new HashSet<>();
    private int scroll;
    private boolean sending;
    private String status = "";
    private int statusColor = Theme.MUTED;
    private boolean failed;

    // uklad (liczony co klatke)
    private final List<Btn> bar = new ArrayList<>();
    private int areaX;
    private int areaY;
    private int areaW;
    private int areaH;
    private float scale = 1f;
    private float imgX;
    private float imgY;

    private final Screen previous;

    public ShotEditorScreen(Path file) {
        this(file, null);
    }

    public ShotEditorScreen(Path file, Screen previous) {
        super(Component.literal("Screenshot"));
        this.previous = previous;
        this.file = file;
        try (var in = Files.newInputStream(file)) {
            image = NativeImage.read(in);
            imgW = image.getWidth();
            imgH = image.getHeight();
            orig = new int[imgW * imgH];
            for (int y = 0; y < imgH; y++) {
                for (int x = 0; x < imgW; x++) {
                    orig[y * imgW + x] = image.getPixel(x, y) | 0xFF000000;
                }
            }
            editable = ChatImages.registerEditable("edit" + System.nanoTime(), image);
        } catch (Exception e) {
            failed = true;
        }
    }

    @Override
    protected void init() {
        if (failed) {
            Minecraft.getInstance().setScreen(null);
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public void removed() {
        if (editable != null) {
            Minecraft.getInstance().getTextureManager().release(editable.tex().id());
            editable = null;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------- narzedzia ----------

    private int radius() {
        return Math.max(1, Math.round(size * Math.max(1f, imgW / 640f) * 0.9f));
    }

    private void stamp(int cx, int cy, int r, int color) {
        int r2 = r * r;
        for (int dy = -r; dy <= r; dy++) {
            int y = cy + dy;
            if (y < 0 || y >= imgH) {
                continue;
            }
            for (int dx = -r; dx <= r; dx++) {
                int x = cx + dx;
                if (x < 0 || x >= imgW || dx * dx + dy * dy > r2) {
                    continue;
                }
                image.setPixel(x, y, color == 0 ? orig[y * imgW + x] : 0xFF000000 | color);
            }
        }
    }

    private void segment(float x0, float y0, float x1, float y1, int r, int color) {
        float dist = (float) Math.hypot(x1 - x0, y1 - y0);
        int steps = Math.max(1, (int) Math.ceil(dist / Math.max(1f, r * 0.5f)));
        for (int i = 0; i <= steps; i++) {
            float t = (float) i / steps;
            stamp(Math.round(x0 + (x1 - x0) * t), Math.round(y0 + (y1 - y0) * t), r, color);
        }
        dirty = true;
    }

    private void redrawAll() {
        for (int y = 0; y < imgH; y++) {
            for (int x = 0; x < imgW; x++) {
                image.setPixel(x, y, orig[y * imgW + x]);
            }
        }
        for (Stroke s : strokes) {
            for (int i = 0; i < s.points.size(); i++) {
                float[] a = s.points.get(i);
                float[] b = i + 1 < s.points.size() ? s.points.get(i + 1) : a;
                segment(a[0], a[1], b[0], b[1], s.radius, s.color);
            }
        }
        dirty = true;
    }

    private void undo() {
        if (!strokes.isEmpty()) {
            strokes.remove(strokes.size() - 1);
            redrawAll();
        }
    }

    private int currentColor() {
        return eraser ? 0 : COLORS[colorIndex];
    }

    private double mouseGuiX() {
        Minecraft mc = Minecraft.getInstance();
        return mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / (double) mc.getWindow().getScreenWidth();
    }

    private double mouseGuiY() {
        Minecraft mc = Minecraft.getInstance();
        return mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / (double) mc.getWindow().getScreenHeight();
    }

    private boolean ctrlDown() {
        long w = Compat.windowHandle(Minecraft.getInstance().getWindow());
        return GLFW.glfwGetKey(w, GLFW.GLFW_KEY_LEFT_CONTROL) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(w, GLFW.GLFW_KEY_RIGHT_CONTROL) == GLFW.GLFW_PRESS;
    }

    private float toImgX(double mx) {
        return (float) ((mx - imgX) / scale);
    }

    private float toImgY(double my) {
        return (float) ((my - imgY) / scale);
    }

    private boolean overImage(double mx, double my) {
        return mx >= imgX && my >= imgY && mx < imgX + imgW * scale && my < imgY + imgH * scale;
    }

    // ---------- zapis i wysylanie ----------

    private Path prepareFile() {
        if (strokes.isEmpty()) {
            return file;
        }
        if (saved != null && savedStrokes == strokes.size()) {
            return saved;
        }
        try {
            String name = file.getFileName().toString();
            String base = name.endsWith(".png") ? name.substring(0, name.length() - 4) : name;
            Path out = file.resolveSibling(base + "_edit.png");
            for (int i = 2; Files.exists(out) && out.equals(saved) == false && i < 1000; i++) {
                out = file.resolveSibling(base + "_edit" + i + ".png");
            }
            image.writeToFile(out);
            saved = out;
            savedStrokes = strokes.size();
            return out;
        } catch (Exception e) {
            say(Lang.t("Could not save"), 0xFFFF5555);
            return null;
        }
    }

    private void say(String text, int color) {
        status = text;
        statusColor = color;
    }

    private void save() {
        Path p = prepareFile();
        if (p != null) {
            say(Lang.t("Saved") + ": " + p.getFileName(), Theme.ACCENT);
        }
    }

    /** Kopiuje obraz do schowka systemowego (bez AWT: PowerShell / osascript / wl-copy / xclip). */
    private void copy() {
        Path p = prepareFile();
        if (p == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        String path = p.toAbsolutePath().toString();
        Thread thread = new Thread(() -> {
            boolean ok = false;
            try {
                String os = System.getProperty("os.name", "").toLowerCase();
                ProcessBuilder pb;
                if (os.contains("win")) {
                    pb = new ProcessBuilder("powershell", "-NoProfile", "-STA", "-Command",
                            "Add-Type -AssemblyName System.Windows.Forms,System.Drawing; "
                                    + "$i=[System.Drawing.Image]::FromFile('" + path.replace("'", "''") + "'); "
                                    + "[System.Windows.Forms.Clipboard]::SetImage($i); $i.Dispose()");
                } else if (os.contains("mac")) {
                    pb = new ProcessBuilder("osascript", "-e",
                            "set the clipboard to (read (POSIX file \"" + path.replace("\"", "") + "\") as \u00abclass PNGf\u00bb)");
                } else {
                    pb = new ProcessBuilder("sh", "-c",
                            "if command -v wl-copy >/dev/null; then wl-copy --type image/png < \"$1\"; "
                                    + "else xclip -selection clipboard -t image/png -i \"$1\"; fi", "sh", path);
                }
                pb.redirectErrorStream(true);
                Process proc = pb.start();
                proc.getInputStream().transferTo(java.io.OutputStream.nullOutputStream());
                ok = proc.waitFor(15, java.util.concurrent.TimeUnit.SECONDS) && proc.exitValue() == 0;
            } catch (Exception e) {
                ok = false;
            }
            boolean result = ok;
            mc.execute(() -> say(result ? Lang.t("Copied to clipboard") : Lang.t("Copy failed on this system"),
                    result ? Theme.ACCENT : 0xFFFF5555));
        }, "nenko-clipboard");
        thread.setDaemon(true);
        thread.start();
    }

    private List<NenkoNet.Friend> friends() {
        List<NenkoNet.Friend> list = new ArrayList<>(NenkoNet.friends().friends());
        list.sort((a, b) -> a.online() == b.online() ? a.name().compareToIgnoreCase(b.name()) : a.online() ? -1 : 1);
        return list;
    }

    private void sendSelected() {
        if (sending || selected.isEmpty()) {
            return;
        }
        Path p = prepareFile();
        if (p == null) {
            return;
        }
        sending = true;
        say(Lang.t("Sending..."), Theme.MUTED);
        sendNext(p, new ArrayList<>(selected), 0, 0);
    }

    private void sendNext(Path p, List<String> ids, int i, int ok) {
        if (i >= ids.size()) {
            sending = false;
            say(Lang.t("Sent") + " " + ok + "/" + ids.size(), ok == ids.size() ? Theme.ACCENT : 0xFFFF5555);
            return;
        }
        say(Lang.t("Sending...") + " " + (i + 1) + "/" + ids.size(), Theme.MUTED);
        ChatImages.send(p, ids.get(i), good -> sendNext(p, ids, i + 1, ok + (good ? 1 : 0)));
    }

    // ---------- uklad i rysowanie ----------

    private void layoutBar() {
        bar.clear();
        int x = 8;
        int y = 6;
        int right = this.width - 8;
        String[][] items = {{String.valueOf(B_BRUSH), Lang.t("Brush")}, {String.valueOf(B_ERASER), Lang.t("Eraser")}};
        for (String[] it : items) {
            int w = BAR_H;
            bar.add(new Btn(Integer.parseInt(it[0]), x, y, w, it[1]));
            x += w + 3;
        }
        x += 4;
        for (int i = 0; i < COLORS.length; i++) {
            bar.add(new Btn(B_COLOR + i, x, y + 3, 12, ""));
            x += 14;
        }
        x += 4;
        bar.add(new Btn(B_SMALLER, x, y, 14, "-"));
        x += 14 + 18;
        bar.add(new Btn(B_BIGGER, x, y, 14, "+"));
        x += 14 + 8;
        int[] ids = {B_UNDO, B_CLEAR, B_SAVE, B_COPY, B_SEND, B_CLOSE};
        String[] labels = {Lang.t("Undo"), Lang.t("Clear"), Lang.t("Save"), Lang.t("Copy"), Lang.t("Send"), Lang.t("Close")};
        for (int i = 0; i < ids.length; i++) {
            int w = BAR_H;
            if (x + w > right) {
                x = 8;
                y += BAR_H + 3;
            }
            bar.add(new Btn(ids[i], x, y, w, labels[i]));
            x += w + 3;
        }
        areaY = y + BAR_H + 6;
    }

    private static final java.util.Map<Integer, String[]> ICONS = java.util.Map.of(
            B_BRUSH, new String[]{"........##", ".......##.", "......##..", ".....##...", "....##....", "..###.....", ".####.....", ".###......", "..........", ".........."},
            B_ERASER, new String[]{"......###.", ".....#####", "....######", "...#####..", "..#####...", ".######...", ".#####....", "..###.....", "##########", ".........."},
            B_UNDO, new String[]{"..#.......", ".##.......", "#########.", ".##....##.", "..#.....##", "........##", ".......##.", "..#####...", "..........", ".........."},
            B_CLEAR, new String[]{"...###....", "##########", ".########.", ".##.##.##.", ".##.##.##.", ".##.##.##.", ".##.##.##.", ".########.", "..........", ".........."},
            B_SAVE, new String[]{"#########.", "#.#####.#.", "#.#####.##", "#.......##", "#.#####.##", "#.#...#.##", "#.#####.##", "##########", "..........", ".........."},
            B_COPY, new String[]{"#####.....", "#...#.....", "#...######", "#...#....#", "#####....#", "....#....#", "....######", "..........", "..........", ".........."},
            B_SEND, new String[]{"#.........", "####......", "########..", "##########", "########..", "####......", "#.........", "..........", "..........", ".........."},
            B_CLOSE, new String[]{"##......##", ".##....##.", "..##..##..", "...####...", "....##....", "...####...", "..##..##..", ".##....##.", "##......##", ".........."});

    private static void drawIcon(GuiGraphics g, int id, int x, int y, int color) {
        String[] rows = ICONS.get(id);
        if (rows == null) {
            return;
        }
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length() && c < 10; c++) {
                if (rows[r].charAt(c) == '#') {
                    g.fill(x + c, y + r, x + c + 1, y + r + 1, color);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0xE6101014);
        if (editable == null) {
            return;
        }
        layoutBar();
        areaX = 8;
        areaW = this.width - 16 - (sendOpen ? PANEL_W + 8 : 0);
        areaH = this.height - areaY - 14;
        scale = Math.min(areaW / (float) imgW, areaH / (float) imgH);
        imgX = areaX + (areaW - imgW * scale) / 2f;
        imgY = areaY + (areaH - imgH * scale) / 2f;

        // rysowanie wg stanu przycisku myszy (precyzja wiekszej niz pelny piksel GUI)
        if (current != null) {
            boolean down = GLFW.glfwGetMouseButton(Compat.windowHandle(Minecraft.getInstance().getWindow()),
                    GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
            if (down) {
                float ix = toImgX(mouseGuiX());
                float iy = toImgY(mouseGuiY());
                float[] last = current.points.get(current.points.size() - 1);
                if (Math.abs(ix - last[0]) + Math.abs(iy - last[1]) >= 0.5f) {
                    current.points.add(new float[] {ix, iy});
                    segment(last[0], last[1], ix, iy, current.radius, current.color);
                }
            } else {
                current = null;
            }
        }
        if (dirty) {
            editable.dyn().upload();
            dirty = false;
        }

        int dw = Math.round(imgW * scale);
        int dh = Math.round(imgH * scale);
        g.fill((int) imgX - 1, (int) imgY - 1, (int) imgX + dw + 1, (int) imgY + dh + 1, 0xFF3A3A44);
        ChatImages.draw(g, editable.tex(), Math.round(imgX), Math.round(imgY), dw, dh);

        String hoverLabel = null;
        int hoverX = 0;
        int hoverY = 0;
        for (Btn b : bar) {
            boolean hover = Ui.inRect(mouseX, mouseY, b.x(), b.y(), b.w(), b.id() >= B_COLOR ? 12 : BAR_H);
            if (b.id() >= B_COLOR) {
                int c = COLORS[b.id() - B_COLOR];
                boolean sel = !eraser && colorIndex == b.id() - B_COLOR;
                g.fill(b.x() - 1, b.y() - 1, b.x() + 13, b.y() + 13, sel ? 0xFFFFFFFF : hover ? 0xFF9A9AA6 : 0xFF3A3A44);
                g.fill(b.x(), b.y(), b.x() + 12, b.y() + 12, 0xFF000000 | c);
            } else {
                boolean active = (b.id() == B_BRUSH && !eraser) || (b.id() == B_ERASER && eraser)
                        || (b.id() == B_SEND && sendOpen);
                Ui.button(g, b.x(), b.y(), b.w(), BAR_H, "", hover || active);
                drawIcon(g, b.id(), b.x() + (b.w() - 10) / 2, b.y() + (BAR_H - 10) / 2, active ? Theme.ACCENT : Theme.TEXT);
                if (hover) {
                    hoverLabel = b.label();
                    hoverX = b.x();
                    hoverY = b.y() + BAR_H + 3;
                }
            }
        }
        if (hoverLabel != null) {
            int tw = this.font.width(hoverLabel);
            int tx = Math.min(hoverX, this.width - tw - 8);
            g.fill(tx - 3, hoverY - 2, tx + tw + 3, hoverY + 10, 0xF0101014);
            g.drawString(this.font, hoverLabel, tx, hoverY, Theme.TEXT);
        }
        // rozmiar pedzla
        for (Btn b : bar) {
            if (b.id() == B_SMALLER) {
                int cx = b.x() + 14 + 9;
                int r = Math.max(1, size + 1);
                g.fill(cx - r, b.y() + 9 - r, cx + r, b.y() + 9 + r, 0xFF000000 | (eraser ? 0xAAAAAA : COLORS[colorIndex]));
            }
        }

        if (sendOpen) {
            drawSendPanel(g, mouseX, mouseY);
        }
        if (!status.isEmpty()) {
            g.drawString(this.font, status, 10, this.height - 11, statusColor);
        }
    }

    private int panelX() {
        return this.width - PANEL_W - 8;
    }

    private int listTop() {
        return areaY + 36;
    }

    private int listBottom() {
        return areaY + areaH - 24;
    }

    private void drawSendPanel(GuiGraphics g, int mx, int my) {
        int x = panelX();
        int h = areaH;
        Ui.draw9(g, Ui.PANEL, x, areaY, PANEL_W, h);
        Ui.draw9(g, Ui.PANEL_O, x, areaY, PANEL_W, h);
        Ui.text(g, Lang.t("Send to friends"), x + 8, areaY + 7, 0.95f, Theme.ACCENT);
        List<NenkoNet.Friend> list = friends();
        boolean all = !list.isEmpty() && selected.size() == list.size();
        drawCheck(g, x + 8, areaY + 21, all);
        Ui.text(g, Lang.t("Select all"), x + 22, areaY + 22, 0.85f, Theme.TEXT);

        int top = listTop();
        int bottom = listBottom();
        int maxScroll = Math.max(0, list.size() * ROW_H - (bottom - top));
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        g.enableScissor(x + 2, top, x + PANEL_W - 2, bottom);
        for (int i = 0; i < list.size(); i++) {
            NenkoNet.Friend f = list.get(i);
            int ry = top + i * ROW_H - scroll;
            if (ry + ROW_H < top || ry > bottom) {
                continue;
            }
            if (Ui.inRect(mx, my, x + 2, ry, PANEL_W - 4, ROW_H) && my >= top && my < bottom) {
                g.fill(x + 3, ry, x + PANEL_W - 3, ry + ROW_H - 1, 0x22FFFFFF);
            }
            drawCheck(g, x + 8, ry + 4, selected.contains(f.uuid()));
            ChatImages.head(g, f.uuid(), f.name(), x + 22, ry + 2, 12);
            g.drawString(this.font, this.font.plainSubstrByWidth(f.name(), PANEL_W - 52), x + 38, ry + 4,
                    f.online() ? Theme.TEXT : Theme.MUTED);
        }
        g.disableScissor();
        if (list.isEmpty()) {
            Ui.text(g, Lang.t("No friends yet"), x + 8, top + 6, 0.85f, Theme.MUTED);
        }
        String label = Lang.t("Send") + " (" + selected.size() + ")";
        int bx = x + 8;
        int by = areaY + h - 21;
        Ui.button(g, bx, by, PANEL_W - 16, 16, label, Ui.inRect(mx, my, bx, by, PANEL_W - 16, 16) && !selected.isEmpty());
    }

    private static void drawCheck(GuiGraphics g, int x, int y, boolean on) {
        g.fill(x, y, x + 9, y + 9, 0xFF6A6A76);
        g.fill(x + 1, y + 1, x + 8, y + 8, 0xFF1A1A20);
        if (on) {
            g.fill(x + 2, y + 2, x + 7, y + 7, 0xFF2ECC71);
        }
    }

    // ---------- wejscie ----------

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (event.button() != 0 || editable == null) {
            return super.mouseClicked(event, doubleClick);
        }
        for (Btn b : bar) {
            int h = b.id() >= B_COLOR ? 12 : BAR_H;
            if (Ui.inRect(mx, my, b.x(), b.y(), b.w(), h)) {
                press(b.id());
                return true;
            }
        }
        if (sendOpen && mx >= panelX()) {
            clickPanel(mx, my);
            return true;
        }
        if (overImage(mx, my)) {
            current = new Stroke(currentColor(), radius());
            float ix = toImgX(mx);
            float iy = toImgY(my);
            current.points.add(new float[] {ix, iy});
            strokes.add(current);
            segment(ix, iy, ix, iy, current.radius, current.color);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void press(int id) {
        if (id >= B_COLOR) {
            colorIndex = id - B_COLOR;
            eraser = false;
            return;
        }
        switch (id) {
            case B_BRUSH -> eraser = false;
            case B_ERASER -> eraser = true;
            case B_SMALLER -> size = Math.max(1, size - 1);
            case B_BIGGER -> size = Math.min(8, size + 1);
            case B_UNDO -> undo();
            case B_CLEAR -> {
                strokes.clear();
                redrawAll();
            }
            case B_SAVE -> save();
            case B_COPY -> copy();
            case B_SEND -> {
                sendOpen = !sendOpen;
                if (sendOpen) {
                    NenkoNet.refreshFriends();
                }
            }
            default -> onClose();
        }
    }

    private void clickPanel(double mx, double my) {
        int x = panelX();
        List<NenkoNet.Friend> list = friends();
        if (my >= areaY + 19 && my < areaY + 33) {
            if (selected.size() == list.size()) {
                selected.clear();
            } else {
                list.forEach(f -> selected.add(f.uuid()));
            }
            return;
        }
        int by = areaY + areaH - 21;
        if (my >= by && my < by + 16) {
            sendSelected();
            return;
        }
        if (my >= listTop() && my < listBottom()) {
            int i = (int) ((my - listTop() + scroll) / ROW_H);
            if (i >= 0 && i < list.size()) {
                String id = list.get(i).uuid();
                if (!selected.remove(id)) {
                    selected.add(id);
                }
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (sendOpen && mouseX >= panelX()) {
            scroll -= (int) Math.signum(scrollY) * ROW_H;
            return true;
        }
        if (overImage(mouseX, mouseY)) {
            size = Math.max(1, Math.min(8, size + (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_Z && ctrlDown()) {
            undo();
            return true;
        }
        return super.keyPressed(event);
    }
}
