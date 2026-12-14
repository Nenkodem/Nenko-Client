package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Lang;
import pl.nenko.client.Theme;

import java.util.ArrayList;
import java.util.List;

/** Wspolna baza wlasnych menu Nenko (glowne i pauzy): przyciski z ikonami, kafelki, naglowek, przelacznik. */
public abstract class NenkoMenuBase extends Screen {
    protected record Item(int x, int y, int w, int h, String label, String icon, boolean tile, boolean accent,
                          boolean enabled, Runnable action) {
        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static final net.minecraft.resources.Identifier LOGO = net.minecraft.resources.Identifier.fromNamespaceAndPath(
            pl.nenko.client.NenkoClient.MOD_ID, "textures/gui/logo.png");

    protected NenkoMenuBase(Component title) {
        super(title);
    }

    /** Lista przyciskow ukladana przez podklase. */
    protected abstract List<Item> items();

    /** Przelacza na zwykle menu Minecrafta. */
    protected abstract void switchToVanilla();

    protected abstract int headingY();

    protected int toggleW() {
        return this.font.width(Lang.t("Minecraft menu")) + 16;
    }

    protected int toggleX() {
        return this.width - toggleW() - 6;
    }

    protected int toggleY() {
        return 6;
    }

    /** Pojedynczy przycisk (200 lub 98 px) z ikona po lewej. */
    protected static Item button(int x, int y, int w, String label, String icon, Runnable action) {
        return new Item(x, y, w, 20, label, icon, false, false, true, action);
    }

    /** Kafelki z ikonami w jednym rzedzie 200 px. */
    protected List<Item> tiles(int cx, int y, List<String[]> defs, java.util.function.Function<String, Runnable> actions) {
        List<Item> out = new ArrayList<>();
        int n = defs.size();
        int gap = 4;
        int tileW = (200 - gap * (n - 1)) / n;
        for (int i = 0; i < n; i++) {
            String id = defs.get(i)[0];
            out.add(new Item(cx - 100 + i * (tileW + gap), y, tileW, 20, defs.get(i)[1], id, true, false, true,
                    actions.apply(id)));
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int lw = 190;
        int lh = lw * 340 / 1358;
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, LOGO, (this.width - lw) / 2,
                headingY() - 14, 0f, 0f, lw, lh, 1358, 340, 1358, 340);
        for (Item it : items()) {
            boolean hover = it.enabled() && it.hit(mouseX, mouseY);
            if (it.tile()) {
                Ui.button(g, it.x(), it.y(), it.w(), it.h(), it.label(), hover);
            } else if (it.accent()) {
                Ui.button(g, it.x(), it.y(), it.w(), it.h(), "", hover);
                int tw = this.font.width(it.label());
                g.drawString(this.font, it.label(), it.x() + (it.w() - tw) / 2, it.y() + 6, Theme.ACCENT);
            } else {
                Ui.button(g, it.x(), it.y(), it.w(), it.h(), it.label(), hover);
            }
        }
        boolean th = mouseX >= toggleX() && mouseX < toggleX() + toggleW() && mouseY >= toggleY() && mouseY < toggleY() + 16;
        Ui.button(g, toggleX(), toggleY(), toggleW(), 16, Lang.t("Minecraft menu"), th);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
            if (mx >= toggleX() && mx < toggleX() + toggleW() && my >= toggleY() && my < toggleY() + 16) {
                switchToVanilla();
                return true;
            }
            for (Item it : items()) {
                if (it.enabled() && it.hit(mx, my)) {
                    it.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
