package kiru.swing.mixin;

import kiru.swing.modules.SmartMining;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=LocalPlayer.class,remap=false)
public abstract class DolphinCameraMixin {
    @Inject(method="getViewYRot",at=@At("RETURN"),cancellable=true)
    private void companion$sweepYaw(float partial,CallbackInfoReturnable<Float> callback){if(SmartMining.smoothLook())callback.setReturnValue(SmartMining.visualYaw(partial,((LocalPlayer)(Object)this).getYRot()));}
}
