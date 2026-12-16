package pl.nenko.client.gui;

import pl.nenko.client.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.NenkoClient;
import pl.nenko.client.ReplayPlayer;
import pl.nenko.client.Theme;

/**
 * Sterowanie odtwarzaniem replayu na ekranie: pauza, predkosc, kamera i pasek przewijania. Pasek jest zawsze widoczny
 * (HUD), a klawisz "Replay controls" (domyslnie R) uwalnia kursor, zeby mozna go bylo klikac i przeciagac.
 */
public class ReplayControlsScreen extends Screen {
    private static final int BAR_H = 44;
    private static final int BTN = 20;

    private boolean dragging;
    private double dragFraction;

    public ReplayControlsScreen() {
        super(Component.literal("Replay controls"));
    }

    private static int barW(int guiW) {
        return Math.min(guiW - 40, 440);
    }

    private static int barX(int guiW) {
        return (guiW - barW(guiW)) / 2;
    }

    private static int barY(int guiH) {
        return guiH - 22 - 4 - BAR_H - 44;
    }

    private static int btnX(int guiW, int i) {
        return barX(guiW) + barW(guiW) / 2 - 46 + i * 24;
    }

    private static int trackX(int guiW) {
        return barX(guiW) + 10;
    }

    private static int trackW(int guiW) {
        return barW(guiW) - 20;
    }

    private static int trackY(int guiH) {
        return barY(guiH) + 31;
    }

    /** Rysuje pasek; mouse = -1 oznacza wersje bez interakcji. dragFraction < 0 = pokaz prawdziwy postep. */
    public static void drawBar(GuiGraphics g, int mouseX, int mouseY, boolean interactive, double dragFraction) {
        Minecraft mc = Minecraft.getInstance();
        int gw = g.guiWidth();
        int gh = g.guiHeight();
        int x = barX(gw);
        int y = barY(gh);
        int w = barW(gw);
        boolean preparing = ReplayPlayer.isPreparing();
        double duration = ReplayPlayer.durationMs();
        double fraction = dragFraction >= 0 ? dragFraction : Math.min(1.0, ReplayPlayer.elapsedMs() / duration);

        Ui.draw9(g, Ui.PANEL, x, y, w, BAR_H);
        Ui.draw9(g, Ui.PANEL_O, x, y, w, BAR_H);

        long sec = (long) (fraction * duration / 1000);
        long total = (long) (duration / 1000);
        String time = String.format("%d:%02d / %d:%02d", sec / 60, sec % 60, total / 60, total % 60);
        NenkoFont.draw(g, mc.font, time, x + 10, y + 8, Theme.TEXT);

        float sp = ReplayPlayer.speed();
        String speed = (sp == (int) sp ? String.valueOf((int) sp) : String.valueOf(sp)) + "x";
        if (preparing) {
            speed = "...";
        } else if (ReplayPlayer.isPaused()) {
            speed += "  PAUSED";
        }
        NenkoFont.draw(g, mc.font, speed, x + w - 10 - NenkoFont.width(mc.font, speed), y + 8, Theme.MUTED);

        String[] icons = {"slow", ReplayPlayer.isPaused() ? "resume" : "pause", "fast", "cam"};
        for (int i = 0; i < 4; i++) {
            int bx = btnX(gw, i);
            boolean active = i != 3 || ReplayPlayer.hasPositions();
            boolean hover = interactive && active && Ui.inRect(mouseX, mouseY, bx, y + 4, BTN, BTN);
            Ui.draw9(g, hover ? Ui.BTN_HOVER : Ui.BTN, bx, y + 4, BTN, BTN);
            PixelIcons.draw(g, icons[i], bx, y + 4, BTN, active);
        }

        // pasek przewijania
        int tx = trackX(gw);
        int tw = trackW(gw);
        int ty = trackY(gh);
        g.fill(tx, ty, tx + tw, ty + 6, 0xFF1B2A22);
        int filled = (int) (tw * fraction);
        g.fill(tx, ty, tx + filled, ty + 6, 0xFF2ECC71);
        if (interactive) {
            g.fill(tx + filled - 3, ty - 3, tx + filled + 3, ty + 9, 0xFFFFFFFF);
        }
        if (!interactive) {
            String key = NenkoClient.REPLAY_CONTROLS_KEY != null
                    ? NenkoClient.REPLAY_CONTROLS_KEY.getTranslatedKeyMessage().getString() : "R";
            String hint = "[" + key + "] controls";
            NenkoFont.draw(g, mc.font, hint, x + w / 2 - 50 - 8 - NenkoFont.width(mc.font, hint), y + 10, Theme.MUTED);
        } else {
            NenkoFont.draw(g, mc.font, Lang.t("Esc - close"), x + w / 2 + 52, y + 10, Theme.MUTED);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (dragging) {
            dragFraction = Math.max(0, Math.min(1, (mouseX - trackX(this.width)) / (double) trackW(this.width)));
        }
        drawBar(graphics, mouseX, mouseY, true, dragging ? dragFraction : -1);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int y = barY(this.height);
            for (int i = 0; i < 4; i++) {
                if (Ui.inRect(event.x(), event.y(), btnX(this.width, i), y + 4, BTN, BTN)) {
                    switch (i) {
                        case 0 -> ReplayPlayer.slower();
                        case 1 -> ReplayPlayer.togglePause();
                        case 2 -> ReplayPlayer.faster();
                        default -> ReplayPlayer.toggleCamera();
                    }
                    return true;
                }
            }
            if (Ui.inRect(event.x(), event.y(), trackX(this.width) - 4, trackY(this.height) - 6, trackW(this.width) + 8, 18)) {
                dragging = true;
                dragFraction = Math.max(0, Math.min(1, (event.x() - trackX(this.width)) / trackW(this.width)));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) {
            dragging = false;
            ReplayPlayer.seekFraction(dragFraction);
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
