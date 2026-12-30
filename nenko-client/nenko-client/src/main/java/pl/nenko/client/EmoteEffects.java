package pl.nenko.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.concurrent.ThreadLocalRandom;

/** Czasteczki dodawane przez niektore emotki; widzi je tylko klient, serwer o nich nie wie. */
final class EmoteEffects {
    private EmoteEffects() {
    }

    static void tick(ClientLevel level, Player player, Emotes.Emote emote, float time, int ticks) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double x = player.getX();
        double y = player.getY();
        double z = player.getZ();
        switch (emote) {
            case CONFETTI -> {
                // jeden strzal z tuby: kolorowe okruchy blokow
                if (time >= 0.25f && time < 0.3f) {
                    Block[] colors = {Blocks.REDSTONE_BLOCK, Blocks.GOLD_BLOCK, Blocks.EMERALD_BLOCK,
                            Blocks.LAPIS_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.AMETHYST_BLOCK};
                    for (int i = 0; i < 90; i++) {
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, colors[i % colors.length].defaultBlockState()),
                                x + random.nextDouble(-0.9, 0.9), y + random.nextDouble(2.3, 3.1), z + random.nextDouble(-0.9, 0.9),
                                random.nextDouble(-0.2, 0.2), random.nextDouble(0.1, 0.5), random.nextDouble(-0.2, 0.2));
                    }
                }
            }
            case HEARTS -> {
                if (time > 0.9f && time < 2f && ticks % 4 == 0) {
                    level.addParticle(ParticleTypes.HEART, x + random.nextDouble(-0.6, 0.6),
                            y + random.nextDouble(1.6, 2.4), z + random.nextDouble(-0.6, 0.6), 0, 0, 0);
                }
            }
            case GUITAR -> {
                // przy nutce "predkosc x" wybiera kolor
                if (ticks % 5 == 0) {
                    level.addParticle(ParticleTypes.NOTE, x + random.nextDouble(-0.8, 0.8),
                            y + random.nextDouble(1.7, 2.3), z + random.nextDouble(-0.8, 0.8), random.nextDouble(), 0, 0);
                }
            }
            default -> {
            }
        }
    }
}
