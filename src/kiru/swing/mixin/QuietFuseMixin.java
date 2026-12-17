package kiru.swing.mixin;

import kiru.swing.modules.QuietTnt;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=PrimedTnt.class,remap=false)
public abstract class QuietFuseMixin {
    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void vector$fuse(Level level,ParticleOptions type,double x,double y,double z,double dx,double dy,double dz){
        if(type==ParticleTypes.SMOKE && level.isClientSide() && QuietTnt.smoke())return;
        level.addParticle(type,x,y,z,dx,dy,dz);
    }
}
