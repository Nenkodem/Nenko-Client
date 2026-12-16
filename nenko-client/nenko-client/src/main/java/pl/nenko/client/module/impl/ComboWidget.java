package pl.nenko.client.module.impl;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/**
 * Licznik combo: ile razy z rzedu trafiles przeciwnika, zanim sam dostales obrazenia.
 * Combo resetuje sie po otrzymaniu obrazen albo gdy przez 3 sekundy nikogo nie trafisz.
 */
public class ComboWidget extends TextWidget {
    private static final long TIMEOUT_MS = 3000L;

    private static int combo;
    private static long lastHit;
    private static boolean wasHurt;
    private static ComboWidget instance;

    public ComboWidget(int x, int y) {
        super("combo", "Combo", false, x, y, ComboWidget::label);
        instance = this;
        withTemplate("00 " + pl.nenko.client.Lang.tr("hud.combo"));
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            ComboWidget self = instance;
            if (self != null && self.isEnabled() && player == mc.player && level.isClientSide()
                    && entity instanceof LivingEntity living && living.isAlive() && living.hurtTime == 0) {
                combo++;
                lastHit = System.currentTimeMillis();
            }
            return InteractionResult.PASS;
        });
    }

    private static String label() {
        if (combo > 0 && System.currentTimeMillis() - lastHit > TIMEOUT_MS) {
            combo = 0;
        }
        return combo + " " + pl.nenko.client.Lang.tr("hud.combo");
    }

    @Override
    public void onTick() {
        if (mc.player == null) {
            combo = 0;
            return;
        }
        boolean hurt = mc.player.hurtTime > 0;
        if (hurt && !wasHurt) {
            combo = 0; // dostales obrazenia - koniec combo
        }
        wasHurt = hurt;
    }
}
