package kiru.swing.mixin;

import java.util.Optional;
import kiru.swing.modules.NoelLabels;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Entity.class, remap = false)
public abstract class NoelNameMixin {
    @Shadow @Final private static EntityDataAccessor<Optional<Component>> DATA_CUSTOM_NAME;

    @Inject(method = "onSyncedDataUpdated(Lnet/minecraft/network/syncher/EntityDataAccessor;)V", at = @At("HEAD"))
    private void vector$nameChange(EntityDataAccessor<?> key, CallbackInfo ci) {
        if (DATA_CUSTOM_NAME.equals(key)) NoelLabels.nameChanged((Entity) (Object) this);
    }
}
