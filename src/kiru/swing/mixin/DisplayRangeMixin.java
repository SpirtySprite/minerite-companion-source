package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Display.class, remap = false)
public abstract class DisplayRangeMixin {
    @Shadow @Final private static EntityDataAccessor<Float> DATA_VIEW_RANGE_ID;
    @Unique private float vector$range;
    @Unique private boolean vector$hasRange;

    // Cache only the synchronized scalar. The current view scale, camera distance,
    // boundary comparison and any culling performed by other mods remain live.
    @WrapOperation(method = "shouldRenderAtSqrDistance", require = 0, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/Display;getViewRange()F"))
    private float vector$viewRange(Display display, Operation<Float> original) {
        if (!vector$hasRange) {
            vector$range = original.call(display);
            vector$hasRange = true;
        }
        return vector$range;
    }

    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("HEAD"))
    private void vector$invalidateRange(EntityDataAccessor<?> key, CallbackInfo ci) {
        if (DATA_VIEW_RANGE_ID.equals(key)) vector$hasRange = false;
    }
}
