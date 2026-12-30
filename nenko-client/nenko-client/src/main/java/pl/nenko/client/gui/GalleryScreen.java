package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import pl.nenko.client.Lang;
import pl.nenko.client.Theme;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Galeria zrzutow ekranu (folder screenshots): siatka miniatur, klik otwiera edytor. */
public class GalleryScreen extends Screen {
    private static final int PAD = 12;
    private static final int CELL_W = 120;
    private static final int CELL_H = 68;
    private static final int GAP = 8;
    private static final int MAX = 2000;

    private final Screen previous;
    private List<Path> shots = new ArrayList<>();
    private int scroll;

    public GalleryScreen(Screen previous) {
        super(Component.literal("Screenshots"));
        this.previous = previous;
    }

    @Override
    protected void init() {
        shots = ChatImages.latestScreenshots(MAX);
        scroll = Math.min(scroll, maxScroll());
    }

    private int cols() {
        int avail = Math.min(this.width - 24, 640) - PAD * 2;
        return Math.max(1, (avail + GAP) / (CELL_W + GAP));
    }

    private int pw() {
        return PAD * 2 + cols() * CELL_W + (cols() - 1) * GAP;
    }

    private int ph() {
        return Math.min(this.height - 16, 340);
    }

    private int px() {
        return (this.width - pw()) / 2;
    }

    private int py() {
        return (this.height - ph()) / 2;
    }

    private int viewTop() {
        return py() + 36;
    }

    private int viewBottom() {
        return py() + ph() - PAD;
    }

    private int rows() {
        return (shots.size() + cols() - 1) / cols();
    }

    private int maxScroll() {
        int content = rows() * (CELL_H + GAP) - GAP;
        return Math.max(0, content - (viewBottom() - viewTop()));
    }

    private int cellX(int i) {
        return px() + PAD + (i % cols()) * (CELL_W + GAP);
    }

    private int cellY(int i) {
        return viewTop() + (i / cols()) * (CELL_H + GAP) - scroll;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, this.width, this.height, 0x88000000);
        Ui.draw9(g, Ui.PANEL, px(), py(), pw(), ph());
        Ui.draw9(g, Ui.PANEL_O, px(), py(), pw(), ph());
        Ui.text(g, Lang.t("Screenshots"), px() + PAD, py() + 12, 1.6f, Theme.TEXT);
        g.fill(px() + PAD, py() + 31, px() + pw() - PAD, py() + 32, 0x33FFFFFF);
        if (shots.isEmpty()) {
            Ui.text(g, Lang.t("No screenshots yet"), px() + PAD, viewTop() + 6, 0.95f, Theme.MUTED);
            return;
        }
        g.enableScissor(px(), viewTop(), px() + pw(), viewBottom());
        for (int i = 0; i < shots.size(); i++) {
            int x = cellX(i);
            int y = cellY(i);
            if (y + CELL_H < viewTop() || y > viewBottom()) {
                continue;
            }
            boolean hover = Ui.inRect(mouseX, mouseY, x, y, CELL_W, CELL_H)
                    && mouseY >= viewTop() && mouseY < viewBottom();
            g.fill(x, y, x + CELL_W, y + CELL_H, 0xFF1A1A22);
            ChatImages.Tex tex = ChatImages.thumb(shots.get(i));
            if (tex != null) {
                float k = Math.min((float) CELL_W / tex.w(), (float) CELL_H / tex.h());
                int w = Math.round(tex.w() * k);
                int h = Math.round(tex.h() * k);
                ChatImages.draw(g, tex, x + (CELL_W - w) / 2, y + (CELL_H - h) / 2, w, h);
            }
            Ui.outline(g, x, y, CELL_W, CELL_H, hover ? Theme.ACCENT : 0xFF3A3A44);
        }
        g.disableScissor();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            if (my >= viewTop() && my < viewBottom()) {
                for (int i = 0; i < shots.size(); i++) {
                    if (Ui.inRect(mx, my, cellX(i), cellY(i), CELL_W, CELL_H)) {
                        Minecraft.getInstance().setScreen(new ShotEditorScreen(shots.get(i), this));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY) * 24));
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
    public void removed() {
        if (!(Minecraft.getInstance().screen instanceof ShotEditorScreen)) {
            ChatImages.releaseThumbs();
        }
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
