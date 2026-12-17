package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import kiru.swing.modules.OreSweep;
import kiru.swing.modules.Perspective;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = Camera.class, remap = false)
public abstract class PerspectiveCameraMixin {
    @ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float vector$orbitYaw(float original, float partialTick) {
        var camera = (Camera)(Object)this;
        return Perspective.yaw(camera, OreSweep.view(camera, original, partialTick, true));
    }

    @ModifyExpressionValue(method = "alignWithEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float vector$orbitPitch(float original, float partialTick) {
        var camera = (Camera)(Object)this;
        return Perspective.pitch(camera, OreSweep.view(camera, original, partialTick, false));
    }

    // Only the held orbit can skip the camera's wall traces. F5 uses the untouched collision chain.
    @WrapOperation(method = "alignWithEntity", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/Camera;getMaxZoom(F)F"))
    private float vector$orbitDistance(Camera camera, float vanilla, Operation<Float> collision) {
        var settings = Perspective.activeSettings(camera);
        if (settings == null) return collision.call(camera, vanilla);
        float radius = settings.radius(vanilla);
        return settings.passThroughBlocks ? radius : collision.call(camera, radius);
    }
}
