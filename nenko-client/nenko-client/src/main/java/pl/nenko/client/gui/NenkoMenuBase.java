package pl.nenko.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import pl.nenko.client.Icons;
import pl.nenko.client.Lang;
import pl.nenko.client.Theme;
import pl.nenko.client.module.impl.ReplayModule;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wspolna baza wlasnych menu Nenko (glowne i pauzy): wlasny wyglad przyciskow (nie minecraftowy),
 * logo otwierajace menu Nenko Client oraz rzad ikon w prawym gornym rogu (ustawienia, galeria, znajomi,
 * powtorki i przelacznik na zwykle menu Minecrafta).
 */
public abstract class NenkoMenuBase extends NenkoBackdropScreen {
    protected record Item(int x, int y, int w, int h, String label, Runnable action, String icon, boolean active) {
        boolean hit(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private record IconBtn(int x, int y, String icon, String label, Runnable action) {
        boolean hit(double mx, double my) {
            return mx >= x && mx < x + ICON_W && my >= y && my < y + ICON_W;
        }
    }

    /** Wymiary w jednostkach wirtualnych (stala wielkosc niezaleznie od GUI Scale). */
    protected static final int BTN_H = 32;
    protected static final int STEP = 38;
    protected static final int BTN_W = 230;
    protected static final int HALF_W = 113;
    private static final int ICON_W = 30;
    private static final int LOGO_W = 240;
    private static final net.minecraft.resources.Identifier LOGO = net.minecraft.resources.Identifier.fromNamespaceAndPath(
            pl.nenko.client.NenkoClient.MOD_ID, "textures/gui/logo.png");

    private final Map<String, Float> anim = new HashMap<>();
    private long lastNanos = System.nanoTime();
    private float dt = 0.016f;

    protected NenkoMenuBase(Component title) {
        super(title);
    }

    /** Lista przyciskow ukladana przez podklase. */
    protected abstract List<Item> items();

    /** Przelacza na zwykle menu Minecrafta. */
    protected abstract void switchToVanilla();

    /** Wysokosc bloku przyciskow (do wysrodkowania calosci na ekranie). */
    protected abstract int blockH();

    /** Y pierwszego przycisku: logo + przyciski sa wysrodkowane w pionie. */
    protected int baseY() {
        return top() + logoH() + 22;
    }

    private int top() {
        return Math.max(40, (this.height - (logoH() + 22 + blockH())) / 2);
    }

    /** Zgodnosc z dotychczasowymi wywolaniami: ikona jest ignorowana (przyciski sa bez ikon). */
    protected static Item button(int x, int y, int w, String label, String icon, Runnable action) {
        return new Item(x, y, w, BTN_H, label, action, null, true);
    }

    /** Maly kwadratowy przycisk z gladka ikona uicon_* (label to podpowiedz po najechaniu). */
    protected static Item iconButton(int x, int y, String icon, String tip, Runnable action, boolean active) {
        return new Item(x, y, BTN_H, BTN_H, tip, action, icon, active);
    }

    private int logoH() {
        return LOGO_W * 340 / 1358;
    }

    private int logoX() {
        return (this.width - LOGO_W) / 2;
    }

    private int logoY() {
        return top();
    }

    private List<IconBtn> icons() {
        Minecraft mc = Minecraft.getInstance();
        Screen self = this;
        List<String[]> defs = new ArrayList<>();
        boolean inWorld = mc.level != null;
        if (!inWorld) {
            defs.add(new String[] {"settings", Lang.t("Settings")});
            defs.add(new String[] {"gallery", Lang.t("Gallery")});
            defs.add(new String[] {"friends", Lang.tr("ui.friends", "Friends")});
            if (pl.nenko.client.CapeManager.ownsSelf()) {
                defs.add(new String[] {"cosmetics", Lang.t("Cosmetics")});
            }
            if (ReplayModule.active()) {
                defs.add(new String[] {"replay", Lang.t("Replays")});
            }
        }
        defs.add(new String[] {"minecraft", Lang.t("Minecraft menu")});
        List<IconBtn> out = new ArrayList<>();
        int x = this.width - 8 - defs.size() * (ICON_W + 5) + 5;
        for (String[] d : defs) {
            Runnable action = switch (d[0]) {
                case "settings" -> () -> mc.setScreen(new ClientSettingsScreen(self));
                case "gallery" -> () -> mc.setScreen(new GalleryScreen(self));
                case "friends" -> () -> mc.setScreen(new FriendsScreen(self));
                case "cosmetics" -> () -> mc.setScreen(new CosmeticsScreen(self));
                case "replay" -> () -> mc.setScreen(new ReplaysScreen(self));
                default -> this::switchToVanilla;
            };
            out.add(new IconBtn(x, 8, d[0], d[1], action));
            x += ICON_W + 5;
        }
        return out;
    }

    private float step(String key, boolean on) {
        float v = anim.getOrDefault(key, 0f);
        v = on ? Math.min(1f, v + dt * 9f) : Math.max(0f, v - dt * 9f);
        anim.put(key, v);
        return v;
    }

    private static int lerp(int a, int b, float t) {
        int r = (int) (((a >> 16) & 255) + ((((b >> 16) & 255) - ((a >> 16) & 255)) * t));
        int gr = (int) (((a >> 8) & 255) + ((((b >> 8) & 255) - ((a >> 8) & 255)) * t));
        int bl = (int) ((a & 255) + (((b & 255) - (a & 255)) * t));
        int al = (int) (((a >>> 24)) + ((((b >>> 24)) - ((a >>> 24))) * t));
        return (al << 24) | (r << 16) | (gr << 8) | bl;
    }

    /** Okragly przycisk (pill): wypelnienie + ramka z gotowych obrazkow, tylko 2 rysowania na przycisk. */
    private static void pill(GuiGraphics g, int x, int y, int w, int h, float t) {
        Ui.draw9Tinted(g, Ui.PILL, x, y, w, h, lerp(0xE0101418, 0xF01B3326, t));
        Ui.draw9Tinted(g, Ui.PILL_O, x, y, w, h, lerp(0xFF1F8F52, 0xFF39E58A, t));
    }

    private void fancy(GuiGraphics g, int x, int y, int w, int h, String label, float t) {
        pill(g, x, y, w, h, t);
        float scale = Math.min(1.25f, (w - 20f) / Math.max(1, NenkoFont.width(this.font, label)));
        Ui.centeredText(g, label, x + w / 2, y + Math.round((h - 9 * scale) / 2f) + 1, scale,
                lerp(0xFFDDE5E0, 0xFFFFFFFF, t));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        float s = FixedScale.s();
        int rw = this.width;
        int rh = this.height;
        this.width = FixedScale.vw();
        this.height = FixedScale.vh();
        g.pose().pushMatrix();
        g.pose().scale(s, s);
        try {
            renderScaled(g, (int) (mouseX / s), (int) (mouseY / s), delta);
        } finally {
            g.pose().popMatrix();
            this.width = rw;
            this.height = rh;
        }
    }

    private void renderScaled(GuiGraphics g, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        dt = Math.min(0.1f, (now - lastNanos) / 1_000_000_000f);
        lastNanos = now;
        super.render(g, mouseX, mouseY, delta);
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, LOGO, logoX(), logoY(), 0f, 0f, LOGO_W,
                logoH(), 1358, 340, 1358, 340);
        Item hovered = null;
        for (Item it : items()) {
            float t = step("b:" + it.label(), it.active() && it.hit(mouseX, mouseY));
            if (it.icon() == null) {
                fancy(g, it.x(), it.y(), it.w(), it.h(), it.label(), t);
                continue;
            }
            pill(g, it.x(), it.y(), it.w(), it.h(), t);
            Icons.drawUi(g, it.icon(), it.x() + (it.w() - 18) / 2, it.y() + (it.h() - 18) / 2, 18,
                    it.active() ? Theme.TEXT : 0xFF6B7570);
            if (it.hit(mouseX, mouseY)) {
                hovered = it;
            }
        }
        String tip = hovered != null ? hovered.label() : null;
        int tipX = hovered != null ? hovered.x() : 0;
        int tipY = hovered != null ? hovered.y() + hovered.h() : 0;
        for (IconBtn b : icons()) {
            float t = step("i:" + b.icon(), b.hit(mouseX, mouseY));
            pill(g, b.x(), b.y(), ICON_W, ICON_W, t);
            Icons.draw(g, b.icon(), b.x() + (ICON_W - 18) / 2, b.y() + (ICON_W - 18) / 2, 18, Theme.TEXT);
            if (t > 0.5f) {
                tip = b.label();
                tipX = b.x() + ICON_W - NenkoFont.width(this.font, b.label());
                tipY = b.y() + ICON_W;
            }
        }
        if (tip != null) {
            int tw = NenkoFont.width(this.font, tip);
            int tx = Math.max(4, Math.min(tipX, this.width - tw - 10));
            int ty = tipY + 6;
            Ui.draw9Tinted(g, Ui.PILL, tx - 6, ty - 4, tw + 12, 16, 0xF0101418);
            NenkoFont.draw(g, this.font, tip, tx, ty, Theme.TEXT);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int rw = this.width;
            int rh = this.height;
            this.width = FixedScale.vw();
            this.height = FixedScale.vh();
            try {
                double mx = event.x() / FixedScale.s();
                double my = event.y() / FixedScale.s();
                for (IconBtn b : icons()) {
                    if (b.hit(mx, my)) {
                        b.action().run();
                        return true;
                    }
                }
                if (mx >= logoX() && mx < logoX() + LOGO_W && my >= logoY() && my < logoY() + logoH()) {
                    Minecraft.getInstance().setScreen(new ClickGuiScreen(this));
                    return true;
                }
                for (Item it : items()) {
                    if (it.hit(mx, my)) {
                        if (it.active()) {
                            it.action().run();
                        }
                        return true;
                    }
                }
            } finally {
                this.width = rw;
                this.height = rh;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
