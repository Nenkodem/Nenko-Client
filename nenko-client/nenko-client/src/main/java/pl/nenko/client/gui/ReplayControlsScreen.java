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

    private static boolean speedOpen;
    private boolean dragging;
    private boolean dragSpeed;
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
            g.fill(stx, sy + 17, stx + stw, sy + 21, 0xFF1B2A22);
            g.fill(stx, sy + 17, stx + (int) (stw * f), sy + 21, 0xFF2ECC71);
            int kx = stx + (int) (stw * f);
            g.fill(kx - 3, sy + 13, kx + 3, sy + 25, 0xFFFFFFFF);
            NenkoFont.draw(g, mc.font, speedText(), sx + SLIDER_W / 2 - NenkoFont.width(mc.font, speedText()) / 2, sy + 3, Theme.TEXT);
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
        if (dragSpeed) {
            ReplayPlayer.setSpeed(speedFromMouse(Minecraft.getInstance(), this.width, mouseX));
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
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragSpeed) {
            dragSpeed = false;
            return true;
        }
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
