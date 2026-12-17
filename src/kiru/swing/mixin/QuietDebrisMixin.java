package kiru.swing.mixin;

import kiru.swing.modules.QuietTnt;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ClientLevel.class,remap=false)
public abstract class QuietDebrisMixin {
    @Inject(method="trackExplosionEffects",at=@At("HEAD"),cancellable=true)
    private void vector$debris(CallbackInfo ci){
        if(QuietTnt.debris())ci.cancel();
    }
}
