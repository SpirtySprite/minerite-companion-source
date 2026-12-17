package kiru.swing.mixin;

import kiru.swing.modules.QuietTnt;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=ParticleEngine.class,remap=false)
public abstract class QuietBlastMixin {
    @Inject(method="createParticle",at=@At("HEAD"),cancellable=true)
    private void vector$blast(ParticleOptions options,double x,double y,double z,double dx,double dy,double dz,CallbackInfoReturnable<Particle> ci){
        if((options==ParticleTypes.EXPLOSION || options==ParticleTypes.EXPLOSION_EMITTER) && QuietTnt.particles())
            ci.setReturnValue(null);
    }
}
