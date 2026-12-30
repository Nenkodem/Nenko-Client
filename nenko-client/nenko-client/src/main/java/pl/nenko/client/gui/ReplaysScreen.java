package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.Theme;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

/** Lista zapisanych nagran (folder nenkoclient/clips): nazwa, dlugosc, serwer, rozmiar, data; usuwanie i otwarcie folderu. */
public class ReplaysScreen extends Screen {
    private static final int ROW_H = 30;
    private static final int PAD = 12;
    private static final int W = 400;

    private record Clip(Path path, String name, long durationSec, String server, long size, long modified) {
    }

    private final Screen previous;
    private final List<Clip> clips = new ArrayList<>();
    private int scroll;
    private int armed = -1;
    private long armedAt;

    public ReplaysScreen(Screen previous) {
        super(Component.literal("Replays"));
        this.previous = previous;
    }

    private static Path dir() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("nenkoclient").resolve("clips");
    }

    @Override
    protected void init() {
        load();
    }

    private void load() {
        clips.clear();
        Path dir = dir();
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(p -> p.getFileName().toString().endsWith(".nrpl"))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .forEach(p -> clips.add(read(p)));
        } catch (Exception ignored) {
            // pusta lista
        }
    }

    private static Clip read(Path p) {
        String name = p.getFileName().toString().replaceAll("\\.nrpl$", "");
        long size = 0;
        long mod = 0;
        long dur = 0;
        String server = "";
        try {
            size = Files.size(p);
            mod = p.toFile().lastModified();
            try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(p)))) {
                byte[] magic = new byte[4];
                in.readFully(magic);
                int version = in.readInt();
                in.readUTF();
                server = in.readUTF();
                long start = in.readLong();
                long end = in.readLong();
                in.readLong();
                long paused = 0;
                if (version >= 2) {
                    int n = in.readInt();
                    long[] v = new long[n];
                    for (int i = 0; i < n; i++) {
                        v[i] = in.readLong();
                    }
                    for (int i = 0; i + 1 < n; i += 2) {
                        paused += v[i + 1] - v[i];
                    }
                }
                dur = Math.max(0, (end - start - paused) / 1000);
            }
        } catch (Exception ignored) {
            // uszkodzony naglowek: pokazemy sama nazwe
        }
        return new Clip(p, name, dur, server, size, mod);
    }

    private int px() {
        return (this.width - W) / 2;
    }

    private int py() {
        return Math.max(10, this.height / 10);
    }

    private int ph() {
        return this.height - py() * 2;
    }

    private int listTop() {
        return py() + 44;
    }

    private int listBottom() {
        return py() + ph() - PAD;
    }

    private int folderX() {
        return px() + W - PAD - 110;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, 0x88000000);
        Ui.draw9(graphics, Ui.PANEL, px(), py(), W, ph());
        Ui.draw9(graphics, Ui.PANEL_O, px(), py(), W, ph());
        Icons.draw(graphics, "replay", px() + PAD, py() + 10, 22, Theme.ACCENT);
        Ui.text(graphics, Lang.tr("replay.list", "Replays"), px() + PAD + 28, py() + 12, 1.6f, Theme.TEXT);
        Ui.button(graphics, folderX(), py() + 10, 110, 20, Lang.tr("replay.folder", "Open folder"),
                Ui.inRect(mouseX, mouseY, folderX(), py() + 10, 110, 20));
        graphics.fill(px() + PAD, py() + 38, px() + W - PAD, py() + 39, 0x33FFFFFF);

        int top = listTop();
        int bottom = listBottom();
        int total = clips.size() * (ROW_H + 2);
        scroll = Math.max(0, Math.min(Math.max(0, total - (bottom - top)), scroll));
        graphics.enableScissor(px(), top, px() + W, bottom);
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        for (int i = 0; i < clips.size(); i++) {
            Clip c = clips.get(i);
            int y = top + i * (ROW_H + 2) - scroll;
            if (y + ROW_H < top || y > bottom) {
                continue;
            }
            int x = px() + PAD;
            int w = W - PAD * 2;
            boolean hov = Ui.inRect(mouseX, mouseY, x, y, w, ROW_H) && mouseY >= top && mouseY < bottom;
            Ui.draw9(graphics, hov ? Ui.TILE_HOVER : Ui.TILE, x, y, w, ROW_H);
            NenkoFont.draw(graphics, this.font, c.name(), x + 8, y + 5, Theme.TEXT);
            String info = String.format("%d:%02d", c.durationSec() / 60, c.durationSec() % 60)
                    + "  |  " + String.format("%.1f MB", c.size() / 1048576.0)
                    + "  |  " + fmt.format(new Date(c.modified()))
                    + (c.server().isEmpty() ? "" : "  |  " + c.server());
            while (info.length() > 1 && NenkoFont.width(this.font, info) > w - 112) {
                info = info.substring(0, info.length() - 1);
            }
            NenkoFont.draw(graphics, this.font, info, x + 8, y + 17, Theme.MUTED);
            boolean isArmed = armed == i && System.currentTimeMillis() - armedAt < 3000;
            Ui.button(graphics, x + w - 46, y + 5, 40, 20, "x",
                    Ui.inRect(mouseX, mouseY, x + w - 46, y + 5, 40, 20));
            Ui.button(graphics, x + w - 96, y + 5, 46, 20, Lang.tr("replay.play", "Play"),
                    Ui.inRect(mouseX, mouseY, x + w - 96, y + 5, 46, 20));
        }
        graphics.disableScissor();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            if (Ui.inRect(mx, my, folderX(), py() + 10, 110, 20)) {
                try {
                    Files.createDirectories(dir());
                    pl.nenko.client.Compat.openFolder(dir());
                } catch (Exception ignored) {
                    // brak
                }
                return true;
            }
            if (my >= listTop() && my < listBottom()) {
                for (int i = 0; i < clips.size(); i++) {
                    int y = listTop() + i * (ROW_H + 2) - scroll;
                    int x = px() + PAD;
                    int w = W - PAD * 2;
                    if (Ui.inRect(mx, my, x + w - 96, y + 5, 46, 20)) {
                        pl.nenko.client.ReplayPlayer.start(clips.get(i).path());
                        return true;
                    }
                    if (Ui.inRect(mx, my, x + w - 46, y + 5, 40, 20)) {
                        Path target = clips.get(i).path();
                        Minecraft.getInstance().setScreen(new ConfirmScreen(this, Lang.t("Delete recording?"),
                                "\"" + clips.get(i).name() + "\" will be permanently deleted.", "Delete", () -> {
                                    try {
                                        Files.deleteIfExists(target);
                                    } catch (Exception ignored) {
                                        // brak
                                    }
                                    load();
                                }));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 16);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(previous);
    }

    @Override
    public boolean isPauseScreen() {
        return pl.nenko.client.ClientSettings.pauseInMenus;
    }
}
