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
                // strzal z tuby: kolorowe okruchy lecace w gore z wylotu i obloczek dymu
                if (time >= Emotes.CONFETTI_SHOT && time < Emotes.CONFETTI_SHOT + 0.2f) {
                    Block[] colors = {Blocks.REDSTONE_BLOCK, Blocks.GOLD_BLOCK, Blocks.EMERALD_BLOCK,
                            Blocks.LAPIS_BLOCK, Blocks.DIAMOND_BLOCK, Blocks.AMETHYST_BLOCK};
                    // wylot jest nad prawym barkiem
                    double yaw = Math.toRadians(player.yBodyRot);
                    double mx = x - Math.cos(yaw) * 0.38;
                    double mz = z - Math.sin(yaw) * 0.38;
                    double my = y + 2.55;
                    for (int i = 0; i < 45; i++) {
                        double rise = random.nextDouble(0.0, 1.0);
                        double spread = 0.1 + rise * 0.6;
                        level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, colors[i % colors.length].defaultBlockState()),
                                mx + random.nextDouble(-spread, spread), my + rise, mz + random.nextDouble(-spread, spread),
                                random.nextDouble(-0.3, 0.3), random.nextDouble(1.0, 2.5), random.nextDouble(-0.3, 0.3));
                    }
                    level.addParticle(ParticleTypes.POOF, mx, my, mz, 0, 0.08, 0);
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
