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
public abstract class NenkoMenuBase extends Screen {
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

    private static final int ICON_W = 22;
    private static final int LOGO_W = 190;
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

    protected abstract int headingY();

    /** Zgodnosc z dotychczasowymi wywolaniami: ikona jest ignorowana (przyciski sa bez ikon). */
    protected static Item button(int x, int y, int w, String label, String icon, Runnable action) {
        return new Item(x, y, w, 22, label, action, null, true);
    }

    /** Maly kwadratowy przycisk z gladka ikona uicon_* (label to podpowiedz po najechaniu). */
    protected static Item iconButton(int x, int y, String icon, String tip, Runnable action, boolean active) {
        return new Item(x, y, 22, 22, tip, action, icon, active);
    }

    private int logoH() {
        return LOGO_W * 340 / 1358;
    }

    private int logoX() {
        return (this.width - LOGO_W) / 2;
    }

    private int logoY() {
        return headingY() - 14;
    }

    private List<IconBtn> icons() {
        Minecraft mc = Minecraft.getInstance();
        Screen self = this;
        List<String[]> defs = new ArrayList<>();
        defs.add(new String[] {"settings", Lang.t("Settings")});
        defs.add(new String[] {"gallery", Lang.t("Gallery")});
        defs.add(new String[] {"friends", Lang.tr("ui.friends", "Friends")});
        if (pl.nenko.client.CapeManager.ownsSelf()) {
            defs.add(new String[] {"cosmetics", Lang.t("Cosmetics")});
        }
        if (ReplayModule.active()) {
            defs.add(new String[] {"replay", Lang.t("Replays")});
        }
        defs.add(new String[] {"minecraft", Lang.t("Minecraft menu")});
        List<IconBtn> out = new ArrayList<>();
        int x = this.width - 6 - defs.size() * (ICON_W + 4) + 4;
        for (String[] d : defs) {
            Runnable action = switch (d[0]) {
                case "settings" -> () -> mc.setScreen(new ClientSettingsScreen(self));
                case "gallery" -> () -> mc.setScreen(new GalleryScreen(self));
                case "friends" -> () -> mc.setScreen(new FriendsScreen(self));
                case "cosmetics" -> () -> mc.setScreen(new CosmeticsScreen(self));
                case "replay" -> () -> mc.setScreen(new ReplaysScreen(self));
                default -> this::switchToVanilla;
            };
            out.add(new IconBtn(x, 6, d[0], d[1], action));
            x += ICON_W + 4;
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

    /** Prostokat z zaokraglonymi rogami (promien r) narysowany poziomymi pasami. */
    private static void roundRect(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        for (int dy = 0; dy < h; dy++) {
            int k = dy < r ? dy : dy >= h - r ? h - 1 - dy : r;
            int inset = k >= r ? 0 : r - (int) Math.round(Math.sqrt((double) r * r - (double) (r - k) * (r - k)));
            g.fill(x + inset, y + dy, x + w - inset, y + dy + 1, color);
        }
    }

    private void fancy(GuiGraphics g, int x, int y, int w, int h, String label, float t) {
        roundRect(g, x, y, w, h, 5, lerp(0xFF1F8F52, 0xFF39E58A, t));
        roundRect(g, x + 1, y + 1, w - 2, h - 2, 4, lerp(0xEE12402A, 0xF01F6A41, t));
        int bar = Math.round(4 * t);
        if (bar > 0) {
            g.fill(x + 4, y + 5, x + 4 + bar, y + h - 5, Theme.ACCENT);
        }
        int tw = this.font.width(label);
        g.drawString(this.font, label, x + (w - tw) / 2 + Math.round(2 * t), y + (h - 8) / 2 + 1,
                lerp(0xFFD6DCD9, 0xFFFFFFFF, t));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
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
            roundRect(g, it.x(), it.y(), it.w(), it.h(), 5, lerp(0xFF1F8F52, 0xFF39E58A, t));
            roundRect(g, it.x() + 1, it.y() + 1, it.w() - 2, it.h() - 2, 4, lerp(0xEE12402A, 0xF01F6A41, t));
            Icons.drawUi(g, it.icon(), it.x() + 4, it.y() + 4, 14, it.active() ? Theme.TEXT : 0xFF6B7570);
            if (it.hit(mouseX, mouseY)) {
                hovered = it;
            }
        }
        if (hovered != null) {
            int tw = this.font.width(hovered.label());
            int tx = Math.max(4, Math.min(hovered.x(), this.width - tw - 8));
            int ty = hovered.y() + hovered.h() + 4;
            roundRect(g, tx - 3, ty - 3, tw + 6, 14, 3, 0xF0101418);
            g.drawString(this.font, hovered.label(), tx, ty, Theme.TEXT);
        }
        String tip = null;
        IconBtn tipBtn = null;
        for (IconBtn b : icons()) {
            float t = step("i:" + b.icon(), b.hit(mouseX, mouseY));
            roundRect(g, b.x(), b.y(), ICON_W, ICON_W, 5, lerp(0xFF1F8F52, 0xFF39E58A, t));
            roundRect(g, b.x() + 1, b.y() + 1, ICON_W - 2, ICON_W - 2, 4, lerp(0xEE12402A, 0xF01F6A41, t));
            Icons.draw(g, b.icon(), b.x() + 4, b.y() + 4, 14, Theme.TEXT);
            if (t > 0.5f) {
                tip = b.label();
                tipBtn = b;
            }
        }
        if (tip != null) {
            int tw = this.font.width(tip);
            int tx = Math.min(tipBtn.x() + ICON_W - tw - 6, this.width - tw - 8);
            tx = Math.max(4, tx);
            int ty = tipBtn.y() + ICON_W + 4;
            roundRect(g, tx - 3, ty - 3, tw + 6, 14, 3, 0xF0101418);
            g.drawString(this.font, tip, tx, ty, Theme.TEXT);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            double mx = event.x();
            double my = event.y();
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
        }
        return super.mouseClicked(event, doubleClick);
    }
}
