package pl.nenko.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BedBlockEntity;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Stale optymalizacje (nie da sie ich wylaczyc): pomijamy to, czego gracz i tak nie widzi albo nie dostrzeze -
 * czasteczki za plecami i wewnatrz pelnych blokow, bardzo dalekie przedmioty, ramki i skrzynie.
 * Kazdy mixin, ktory tego uzywa, jest "require = 0", wiec w razie zmian w grze po prostu nic nie robi.
 */
public final class Perf {
    private static final double ITEM_DIST = 32.0;
    private static final double FRAME_DIST = 48.0;
    private static final double BLOCK_ENTITY_DIST = 40.0;

    private Perf() {
    }

    private static Entity camera() {
        return Minecraft.getInstance().getCameraEntity();
    }

    /** Czy wolno stosowac odrzucanie "za plecami kamery" (nie w trzeciej osobie, nie przy widoku rozmowcy, nie w replayu). */
    private static boolean firstPersonOnly(Minecraft mc, Entity cam) {
        return cam != null && cam == mc.player && mc.options.getCameraType().isFirstPerson()
                && !CallManager.localViewWanted() && !ReplayPlayer.isPlaying();
    }

    /** Czy czasteczke o tych parametrach mozna w ogole nie tworzyc. */
    public static boolean skipParticle(ParticleOptions options, double x, double y, double z) {
        Minecraft mc = Minecraft.getInstance();
        Entity cam = camera();
        if (mc.level == null || cam == null) {
            return false;
        }
        double dx = x - cam.getX();
        double dy = y - cam.getEyeY();
        double dz = z - cam.getZ();
        double dist2 = dx * dx + dy * dy + dz * dz;
        // wlasne swiecace kropki efektow mikstur tuz przy kamerze w pierwszej osobie
        if (dist2 < 2.0 && firstPersonOnly(mc, cam)
                && options.getType() == ParticleTypes.ENTITY_EFFECT) {
            return true;
        }
        // za plecami gracza (nie przy samej kamerze)
        if (dist2 > 4.0 && firstPersonOnly(mc, cam)) {
            Vec3 look = cam.getLookAngle();
            double dot = (dx * look.x + dy * look.y + dz * look.z) / Math.sqrt(dist2);
            if (dot < -0.15) {
                return true;
            }
        }
        // wewnatrz pelnego, nieprzezroczystego bloku
        BlockPos pos = BlockPos.containing(x, y, z);
        BlockState state = mc.level.getBlockState(pos);
        return state.canOcclude() && state.isCollisionShapeFullBlock(mc.level, pos);
    }

    /** Czy encji nie trzeba rysowac (bardzo daleko, a drobna). */
    public static boolean skipEntity(Entity entity, double cx, double cy, double cz) {
        if (!ClientSettings.distanceLimits) {
            return false;
        }
        double dx = entity.getX() - cx;
        double dy = entity.getY() - cy;
        double dz = entity.getZ() - cz;
        double d2 = dx * dx + dy * dy + dz * dz;
        if (entity instanceof ItemEntity || entity instanceof ExperienceOrb) {
            return d2 > ITEM_DIST * ITEM_DIST;
        }
        if (entity instanceof ItemFrame || entity instanceof ArmorStand) {
            return d2 > FRAME_DIST * FRAME_DIST;
        }
        return false;
    }

    /** Czy encji bloku (skrzynia, znak, lozko...) nie trzeba rysowac, bo jest daleko. */
    public static boolean skipBlockEntity(BlockEntity be) {
        if (!ClientSettings.distanceLimits) {
            return false;
        }
        Entity cam = camera();
        if (cam == null || !(be instanceof ChestBlockEntity || be instanceof EnderChestBlockEntity
                || be instanceof ShulkerBoxBlockEntity || be instanceof SignBlockEntity || be instanceof BedBlockEntity
                || be instanceof BannerBlockEntity || be instanceof SkullBlockEntity || be instanceof DecoratedPotBlockEntity
                || be instanceof BellBlockEntity || be instanceof LecternBlockEntity || be instanceof EnchantingTableBlockEntity)) {
            return false;
        }
        BlockPos p = be.getBlockPos();
        double dx = p.getX() + 0.5 - cam.getX();
        double dy = p.getY() + 0.5 - cam.getY();
        double dz = p.getZ() + 0.5 - cam.getZ();
        return dx * dx + dy * dy + dz * dz > BLOCK_ENTITY_DIST * BLOCK_ENTITY_DIST;
    }
}
