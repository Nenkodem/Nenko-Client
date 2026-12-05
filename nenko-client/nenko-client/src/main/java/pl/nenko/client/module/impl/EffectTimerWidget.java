package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.HudWidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Effect Timer: te same ikonki efektow co w vanilli (prawy gorny rog), ale z licznikiem czasu na ikonce
 * (np. 3m albo 52s) i z mozliwoscia przesuwania w edytorze HUD. Gdy jest wlaczony, vanillowe ikonki
 * sa ukrywane (robi to GuiEffectsMixin), zeby nie byly narysowane podwojnie.
 */
public class EffectTimerWidget extends HudWidget {
    private static final int SLOT = 25;
    private static final int ICON = 24;
    private static final int PER_ROW = 6;
    private static final int[] TIME_PRESETS = {0xFFFFFFFF, 0xFFC8C8C8, 0xFF2ECC71, 0xFF55FFFF, 0xFF5599FF,
            0xFFFF77FF, 0xFFFF5555, 0xFFFFC832};
    private static final Identifier BG = Identifier.withDefaultNamespace("hud/effect_background");
    private static final Identifier BG_AMBIENT = Identifier.withDefaultNamespace("hud/effect_background_ambient");

    private static EffectTimerWidget instance;

    private final ColorSetting timeColor;

    private record Entry(Identifier sprite, boolean ambient, boolean good, int ticks, boolean infinite) {
    }

    public EffectTimerWidget(int x, int y) {
        super("effects", "Effect Timer", false, x, y, 1.0f);
        timeColor = addSetting(new ColorSetting("timecolor", "Time color", TIME_PRESETS[0], TIME_PRESETS));
        instance = this;
    }

    /** Czy vanillowe ikonki efektow maja byc ukryte (bo rysujemy wlasne). */
    public static boolean replacesVanilla() {
        return instance != null && instance.isEnabled();
    }

    private static Identifier sprite(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, "mob_effect/" + path);
    }

    /** Lista efektow jest przeliczana raz na tick gry (a nie kilka razy na klatke). */
    private List<Entry> cached = new ArrayList<>();
    private int cachedTick = -1;

    private List<Entry> entries() {
        int tick = mc.player == null ? -2 : mc.player.tickCount;
        if (tick == cachedTick) {
            return new ArrayList<>(cached);
        }
        cachedTick = tick;
        cached = buildEntries();
        return new ArrayList<>(cached);
    }

    private List<Entry> buildEntries() {
        List<Entry> good = new ArrayList<>();
        List<Entry> bad = new ArrayList<>();
        if (mc.player != null) {
            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(effect.getEffect().value());
                if (id == null) {
                    continue;
                }
                boolean beneficial = effect.getEffect().value().isBeneficial();
                Entry entry = new Entry(sprite(id.getNamespace(), id.getPath()), effect.isAmbient(), beneficial,
                        effect.getDuration(), effect.isInfiniteDuration());
                (beneficial ? good : bad).add(entry);
            }
        }
        List<Entry> all = new ArrayList<>(good);
        all.addAll(bad);
        return all;
    }

    private List<Entry> entriesOrPreview() {
        List<Entry> list = entries();
        if (list.isEmpty() && mc.screen instanceof pl.nenko.client.gui.HudEditorScreen) {
            list.add(new Entry(sprite("minecraft", "speed"), false, true, 4100, false));
            list.add(new Entry(sprite("minecraft", "strength"), false, true, 1040, false));
            list.add(new Entry(sprite("minecraft", "weakness"), false, false, 600, false));
        }
        return list;
    }

    private static String format(int ticks) {
        int seconds = Math.max(0, (ticks + 19) / 20);
        if (seconds >= 3600) {
            return (seconds / 3600) + "h";
        }
        if (seconds >= 60) {
            return (seconds / 60) + "m";
        }
        return seconds + "s";
    }

    /** Ile rzedow zajmuja ikonki (korzystne i szkodliwe osobno, kazda grupa zawija sie po 6). */
    private static int rowCount(List<Entry> list) {
        int good = 0;
        for (Entry entry : list) {
            if (entry.good()) {
                good++;
            }
        }
        int bad = list.size() - good;
        return (good + PER_ROW - 1) / PER_ROW + (bad + PER_ROW - 1) / PER_ROW;
    }

    @Override
    public boolean shouldRender() {
        return mc.player != null && !mc.player.getActiveEffects().isEmpty();
    }

    @Override
    public int getWidth() {
        return PER_ROW * SLOT - 1;
    }

    @Override
    public int getHeight() {
        return Math.max(1, rowCount(entriesOrPreview())) * SLOT - 1;
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        List<Entry> list = entriesOrPreview();
        int row = 0;
        for (int group = 0; group < 2; group++) {
            boolean wantGood = group == 0;
            int column = 0;
            boolean any = false;
            for (Entry entry : list) {
                if (entry.good() != wantGood) {
                    continue;
                }
                any = true;
                // ikonki ukladamy od prawej krawedzi (tak jak w vanilli)
                int x = getWidth() - ICON - column * SLOT;
                drawEntry(graphics, entry, x, row * SLOT);
                column++;
                if (column == PER_ROW) {
                    column = 0;
                    row++;
                    any = false;
                }
            }
            if (any) {
                row++;
            }
        }
    }

    private void drawEntry(GuiGraphics graphics, Entry entry, int x, int y) {
        // migotanie, gdy efekt zaraz sie skonczy (jak w vanilli)
        boolean blink = !entry.infinite() && entry.ticks() <= 200;
        int color = 0xFFFFFFFF;
        if (blink) {
            float pulse = (float) (0.5 + 0.5 * Math.cos(System.currentTimeMillis() / 160.0));
            color = ((int) (255 * (0.3f + 0.7f * pulse)) << 24) | 0xFFFFFF;
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.ambient() ? BG_AMBIENT : BG, x, y, ICON, ICON);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, entry.sprite(), x + 3, y + 3, 18, 18, color);

        String text = entry.infinite() ? "**" : format(entry.ticks());
        graphics.pose().pushMatrix();
        graphics.pose().translate(x + ICON / 2f, y + ICON - 8f);
        graphics.pose().scale(0.75f, 0.75f);
        int half = mc.font.width(text) / 2;
        // cien wokol cyfr (ciemny obrys), zeby licznik nie zlewal sie z ikonka
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                if (dx != 0 || dy != 0) {
                    graphics.drawString(mc.font, text, -half + dx, dy, 0xAA3A3A3A, false);
                }
            }
        }
        graphics.drawString(mc.font, text, -half, 0, timeColor.get(), false);
        graphics.pose().popMatrix();
    }
}
