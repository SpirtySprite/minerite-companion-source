package kiru.swing.mixin;

import kiru.swing.ui.ClientBrand;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=Minecraft.class,remap=false)
public abstract class ClientWindowTitleMixin {
    @Inject(method="createTitle",at=@At("RETURN"),cancellable=true)
    private void companion$windowTitle(CallbackInfoReturnable<String> result) {
        result.setReturnValue(ClientBrand.name() + " · " + result.getReturnValue());
    }
}
