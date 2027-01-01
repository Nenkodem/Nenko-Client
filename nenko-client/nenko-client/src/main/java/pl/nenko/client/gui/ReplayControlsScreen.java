package pl.nenko.client.gui;

import pl.nenko.client.CursorLock;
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

    private static boolean speedOpen;
    private boolean dragging;
    private boolean dragSpeed;
    private boolean rotating;
    private boolean moved;
    private double lastRawX;
    private double lastRawY;
    private double downRawX;
    private double downRawY;
    private boolean locked;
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
        return barX(guiW) + barW(guiW) / 2 - BTN / 2;
    }

    private static String speedText() {
        float sp = ReplayPlayer.speed();
        float r = Math.round(sp * 100f) / 100f;
        return (r == (int) r ? String.valueOf((int) r) : String.valueOf(r)) + "x";
    }

    private static int speedBtnW(Minecraft mc) {
        return NenkoFont.width(mc.font, "0.00x") + 14;
    }

    private static int speedBtnX(Minecraft mc, int guiW) {
        return barX(guiW) + barW(guiW) - 8 - speedBtnW(mc);
    }

    private static final int SLIDER_W = 230;
    private static final int SLIDER_H = 30;

    private static int sliderX(Minecraft mc, int guiW) {
        return barX(guiW) + barW(guiW) - SLIDER_W;
    }

    private static int sliderY(int guiH) {
        return barY(guiH) - SLIDER_H - 4;
    }

    private static int sliderTrackX(Minecraft mc, int guiW) {
        return sliderX(mc, guiW) + 12;
    }

    private static int sliderTrackW() {
        return SLIDER_W - 24;
    }

    private static float speedFromMouse(Minecraft mc, int guiW, double mouseX) {
        double f = Math.max(0, Math.min(1, (mouseX - sliderTrackX(mc, guiW)) / sliderTrackW()));
        return (float) (0.05 + f * (4.0 - 0.05));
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

        if (preparing) {
            NenkoFont.draw(g, mc.font, "...", x + w - 10 - NenkoFont.width(mc.font, "..."), y + 8, Theme.MUTED);
        } else {
            int sbx = speedBtnX(mc, gw);
            int sbw = speedBtnW(mc);
            boolean sh = interactive && Ui.inRect(mouseX, mouseY, sbx, y + 4, sbw, BTN);
            Ui.draw9(g, sh || (interactive && speedOpen) ? Ui.BTN_HOVER : Ui.BTN, sbx, y + 4, sbw, BTN);
            String st = speedText();
            NenkoFont.draw(g, mc.font, st, sbx + (sbw - NenkoFont.width(mc.font, st)) / 2, y + 9, Theme.TEXT);
        }
        if (ReplayPlayer.isPaused() && !preparing) {
            NenkoFont.draw(g, mc.font, "PAUSED", x + 10 + NenkoFont.width(mc.font, time) + 10, y + 8, Theme.MUTED);
        }

        String[] icons = {ReplayPlayer.isPaused() ? "resume" : "pause"};
        for (int i = 0; i < 1; i++) {
            int bx = btnX(gw, i);
            boolean active = true;
            boolean hover = interactive && active && Ui.inRect(mouseX, mouseY, bx, y + 4, BTN, BTN);
            Ui.draw9(g, hover ? Ui.BTN_HOVER : Ui.BTN, bx, y + 4, BTN, BTN);
            PixelIcons.draw(g, icons[i], bx, y + 4, BTN, active);
        }

        if (interactive && speedOpen) {
            int sx = sliderX(mc, gw);
            int sy = sliderY(gh);
            Ui.draw9(g, Ui.PANEL, sx, sy, SLIDER_W, SLIDER_H);
            Ui.draw9(g, Ui.PANEL_O, sx, sy, SLIDER_W, SLIDER_H);
            int stx = sliderTrackX(mc, gw);
            int stw = sliderTrackW();
            double f = (ReplayPlayer.speed() - 0.05) / (4.0 - 0.05);
            g.fill(stx, sy + 17, stx + stw, sy + 21, Theme.c(0xFF1B2A22));
            g.fill(stx, sy + 17, stx + (int) (stw * f), sy + 21, Theme.c(0xFF2ECC71));
            int kx = stx + (int) (stw * f);
            g.fill(kx - 3, sy + 13, kx + 3, sy + 25, 0xFFFFFFFF);
            NenkoFont.draw(g, mc.font, speedText(), sx + SLIDER_W / 2 - NenkoFont.width(mc.font, speedText()) / 2, sy + 3, Theme.TEXT);
        }

        // pasek przewijania
        int tx = trackX(gw);
        int tw = trackW(gw);
        int ty = trackY(gh);
        g.fill(tx, ty, tx + tw, ty + 6, Theme.c(0xFF1B2A22));
        int filled = (int) (tw * fraction);
        g.fill(tx, ty, tx + filled, ty + 6, Theme.c(0xFF2ECC71));
        if (interactive) {
            g.fill(tx + filled - 3, ty - 3, tx + filled + 3, ty + 9, 0xFFFFFFFF);
        }
        if (!interactive) {
            String key = NenkoClient.REPLAY_CONTROLS_KEY != null
                    ? pl.nenko.client.KeyCombos.label(NenkoClient.REPLAY_CONTROLS_KEY) : "R";
            String hint = "[" + key + "] controls";
            NenkoFont.draw(g, mc.font, hint, x + w / 2 - 50 - 8 - NenkoFont.width(mc.font, hint), y + 10, Theme.MUTED);
        } else {

        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        if (dragSpeed) {
            ReplayPlayer.setSpeed(speedFromMouse(Minecraft.getInstance(), this.width, mouseX));
        }
        if (rotating) {
            double rx = CursorLock.x(Minecraft.getInstance());
            double ry = CursorLock.y(Minecraft.getInstance());
            if (Math.abs(rx - downRawX) + Math.abs(ry - downRawY) > 3) {
                moved = true;
            }
            if (moved && ReplayPlayer.isFlying()) {
                double sens = Minecraft.getInstance().options.sensitivity().get() * 0.6 + 0.2;
                double k = sens * sens * sens * 8.0;
                ReplayPlayer.flyTurn((rx - lastRawX) * k, (ry - lastRawY) * k);
            }
            lastRawX = rx;
            lastRawY = ry;
        }
        if (dragging) {
            dragFraction = Math.max(0, Math.min(1, (mouseX - trackX(this.width)) / (double) trackW(this.width)));
        }
        drawBar(graphics, mouseX, mouseY, true, dragging ? dragFraction : -1);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int y = barY(this.height);
            Minecraft mc = Minecraft.getInstance();
            if (speedOpen && Ui.inRect(event.x(), event.y(), sliderX(mc, this.width), sliderY(this.height), SLIDER_W, SLIDER_H)) {
                dragSpeed = true;
                ReplayPlayer.setSpeed(speedFromMouse(mc, this.width, event.x()));
                return true;
            }
            if (Ui.inRect(event.x(), event.y(), speedBtnX(mc, this.width), y + 4, speedBtnW(mc), BTN)) {
                speedOpen = !speedOpen;
                return true;
            }
            if (Ui.inRect(event.x(), event.y(), btnX(this.width, 0), y + 4, BTN, BTN)) {
                ReplayPlayer.togglePause();
                return true;
            }
            if (Ui.inRect(event.x(), event.y(), trackX(this.width) - 4, trackY(this.height) - 6, trackW(this.width) + 8, 18)) {
                dragging = true;
                dragFraction = Math.max(0, Math.min(1, (event.x() - trackX(this.width)) / trackW(this.width)));
                return true;
            }
        }
        if (event.button() == 1 && !Ui.inRect(event.x(), event.y(), barX(this.width), barY(this.height), barW(this.width), BAR_H)) {
            // prawy klik na kontener, ktory nagrywajacy otworzyl w klipie
            return ReplayPlayer.openRecordedContainer(Minecraft.getInstance());
        }
        if (event.button() == 0 && !(speedOpen && Ui.inRect(event.x(), event.y(), sliderX(Minecraft.getInstance(), this.width), sliderY(this.height), SLIDER_W, SLIDER_H))
                && !Ui.inRect(event.x(), event.y(), barX(this.width), barY(this.height), barW(this.width), BAR_H)) {
            // trzymany lewy przycisk na scenie obraca kamere (lot swobodny); krotki klik wybiera gracza
            Minecraft mc = Minecraft.getInstance();
            rotating = true;
            moved = false;
            downRawX = CursorLock.x(mc);
            downRawY = CursorLock.y(mc);
            lastRawX = downRawX;
            lastRawY = downRawY;
            if (ReplayPlayer.isFlying()) {
                // w locie swobodnym kursor znika i kamera obraca sie jak zwykle
                CursorLock.lock(mc);
                locked = true;
            }
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragSpeed) {
            dragSpeed = false;
            return true;
        }
        if (rotating) {
            rotating = false;
            releaseCursor();
            if (!moved) {
                ReplayPlayer.requestPick();
            }
            return true;
        }
        if (dragging) {
            dragging = false;
            ReplayPlayer.seekFraction(dragFraction);
            return true;
        }
        return super.mouseReleased(event);
    }

    private void releaseCursor() {
        if (locked) {
            locked = false;
            CursorLock.unlock(Minecraft.getInstance(), downRawX, downRawY);
        }
    }

    @Override
    public void removed() {
        releaseCursor();
        super.removed();
    }

    /** Bez rozmycia i przyciemnienia tla: sterowanie jest tylko nakladka na swiat. */
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void onClose() {
        // Esc otwiera menu pauzy; po jego zamknieciu sterowanie otwiera sie samo
        Minecraft.getInstance().setScreen(null);
        Minecraft.getInstance().pauseGame(false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
