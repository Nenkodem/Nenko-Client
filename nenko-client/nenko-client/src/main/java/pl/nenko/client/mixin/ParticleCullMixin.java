package pl.nenko.client.mixin;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.nenko.client.Perf;

/** Nie tworzy czasteczek, ktorych gracz i tak nie zobaczy (za plecami, wewnatrz pelnego bloku). */
@Mixin(ParticleEngine.class)
public abstract class ParticleCullMixin {
    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true, require = 0)
    private void nenko$cull(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz,
                            CallbackInfoReturnable<Particle> cir) {
        if (Perf.skipParticle(options, x, y, z)) {
            cir.setReturnValue(null);
        }
    }
}
