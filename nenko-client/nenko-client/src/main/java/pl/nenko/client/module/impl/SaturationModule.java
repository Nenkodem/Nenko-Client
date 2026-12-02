package pl.nenko.client.module.impl;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import pl.nenko.client.module.Module;

/**
 * Saturacja jak w AppleSkin: zloty obrys na ikonach glodu pokazuje, ile masz saturacji
 * (kazda ikona = 2 punkty, polowa ikony = 1 punkt). Dopoki saturacja jest, glod nie spada.
 */
public class SaturationModule extends Module {
    private static final int GOLD = 0xFFFFC832;
    private static final int ICON = 9;
    private static final int ICON_STEP = 8;

    public SaturationModule() {
        super("saturation", "Saturation", true);
    }

    /** Rysuje nakladke na pasku glodu (wywolywane z HUD, po vanillowym pasku). */
    public void render(GuiGraphics graphics) {
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        if (mc.player.isCreative() || mc.player.isSpectator()) {
            return; // w tych trybach pasek glodu nie jest widoczny
        }
        if (mc.player.getVehicle() instanceof LivingEntity) {
            return; // na wierzchowcu zamiast glodu jest zdrowie wierzchowca
        }

        float saturation = mc.player.getFoodData().getSaturationLevel();
        if (saturation <= 0f) {
            return;
        }

        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - 39;

        for (int i = 0; i < 10; i++) {
            float amount = Math.max(0f, Math.min(2f, saturation - i * 2f));
            if (amount <= 0f) {
                break;
            }
            int x = right - i * ICON_STEP - ICON;
            // pelna ikona = caly obrys, polowa = obrys tylko po prawej stronie ikony
            int from = amount >= 2f ? x : x + ICON / 2;
            int to = x + ICON;
            graphics.fill(from, top, to, top + 1, GOLD);
            graphics.fill(from, top + ICON - 1, to, top + ICON, GOLD);
            if (amount >= 2f) {
                graphics.fill(x, top, x + 1, top + ICON, GOLD);
            }
            graphics.fill(to - 1, top, to, top + ICON, GOLD);
        }
    }
}
