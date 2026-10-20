package kiru.swing.mixin;

import kiru.swing.modules.AutoMining;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = KeyMapping.class, remap = false)
public abstract class AutoInputMixin {
    @Inject(method = "isDown", at = @At("RETURN"), cancellable = true)
    private void kiru$heldInput(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(AutoMining.input((KeyMapping) (Object) this, callback.getReturnValue()));
    }
}
