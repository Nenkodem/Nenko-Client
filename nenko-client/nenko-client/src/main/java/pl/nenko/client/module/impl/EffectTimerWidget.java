package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import pl.nenko.client.gui.Ui;
import pl.nenko.client.module.ColorSetting;
import pl.nenko.client.module.HudWidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Effect Timer: lista aktywnych efektow mikstur z pozostalym czasem.
 * Czas to minuty i sekundy (np. 3:25), a gdy zostalo mniej niz minuta - same sekundy (np. 42s).
 * Gdy nie masz zadnego efektu, element sie nie wyswietla (w edytorze HUD widac przyklad).
 */
public class EffectTimerWidget extends HudWidget {
    private static final int ROW_H = 12;
    private static final int PAD = 5;
    private static final int GAP = 10;
    private static final int[] TIME_PRESETS = {0xFFFFFFFF, 0xFFC8C8C8, 0xFF2ECC71, 0xFF55FFFF, 0xFF5599FF,
            0xFFFF77FF, 0xFFFF5555, 0xFFFFC832};

    private final ColorSetting timeColor;

    private record Row(String name, String time) {
    }

    public EffectTimerWidget(int x, int y) {
        super("effects", "Effect Timer", false, x, y, 1.0f);
        addStyleSettings();
        timeColor = addSetting(new ColorSetting("timecolor", "Time color", 0xFFFFC832, TIME_PRESETS));
    }

    private static String format(int ticks) {
        int seconds = Math.max(0, (ticks + 19) / 20);
        if (seconds < 60) {
            return seconds + "s";
        }
        return (seconds / 60) + ":" + String.format("%02d", seconds % 60);
    }

    private static String roman(int level) {
        return switch (level) {
            case 1 -> " II";
            case 2 -> " III";
            case 3 -> " IV";
            case 4 -> " V";
            default -> level > 4 ? " " + (level + 1) : "";
        };
    }

    private List<Row> rows() {
        List<Row> rows = new ArrayList<>();
        if (mc.player != null) {
            for (MobEffectInstance effect : mc.player.getActiveEffects()) {
                String name = effect.getEffect().value().getDisplayName().getString() + roman(effect.getAmplifier());
                String time = effect.isInfiniteDuration() ? "**" : format(effect.getDuration());
                rows.add(new Row(name, time));
            }
        }
        return rows;
    }

    private List<Row> rowsOrPreview() {
        List<Row> rows = rows();
        if (rows.isEmpty() && mc.screen instanceof pl.nenko.client.gui.HudEditorScreen) {
            rows.add(new Row("Speed II", "3:25"));
            rows.add(new Row("Strength", "42s"));
        }
        return rows;
    }

    @Override
    public boolean shouldRender() {
        return !rows().isEmpty();
    }

    @Override
    public int getWidth() {
        int width = 60;
        for (Row row : rowsOrPreview()) {
            width = Math.max(width, PAD * 2 + mc.font.width(row.name()) + GAP + mc.font.width(row.time()));
        }
        return width;
    }

    @Override
    public int getHeight() {
        return Math.max(1, rowsOrPreview().size()) * ROW_H + PAD * 2 - 2;
    }

    @Override
    protected void drawContent(GuiGraphics graphics) {
        List<Row> rows = rowsOrPreview();
        int width = getWidth();
        if (isBackgroundShown()) {
            Ui.draw9Tinted(graphics, Ui.HUD_TINT, 0, 0, width, getHeight(), getBackgroundColor());
        }
        int y = PAD;
        for (Row row : rows) {
            graphics.drawString(mc.font, row.name(), PAD, y, getStyledTextColor());
            graphics.drawString(mc.font, row.time(), width - PAD - mc.font.width(row.time()), y, timeColor.get());
            y += ROW_H;
        }
    }
}
