package kiru.swing.mixin;

import kiru.swing.modules.AutoMining;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=LocalPlayer.class,remap=false)
public abstract class TunnelFlightInputMixin {
    @Inject(method="modifyInput",at=@At("RETURN"),cancellable=true)
    private void companion$tunnelFlightInput(Vec2 input,CallbackInfoReturnable<Vec2> result){
        var correction=kiru.swing.modules.OreSweep.driving()?kiru.swing.modules.OreSweep.flightInput():
            kiru.swing.modules.AutoTnt.active()?kiru.swing.modules.AutoTnt.flightInput():AutoMining.flightCorrection();
        if(correction!=null)result.setReturnValue(correction);
    }
}
