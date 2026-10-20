package kiru.swing.mixin;
import kiru.swing.modules.SmoothZoom;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=Camera.class,remap=false)
public abstract class SmoothZoomCameraMixin {
    @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true)
    private void companion$zoom(float partial,CallbackInfoReturnable<Float> ci){ci.setReturnValue(SmoothZoom.fov(ci.getReturnValue()));}
}
