package kiru.swing.mixin;

import kiru.swing.modules.QuietTnt;
import net.minecraft.client.renderer.entity.TntRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=TntRenderer.class,remap=false)
public abstract class QuietFlashMixin {
    @Inject(method="isLit(F)Z",at=@At("HEAD"),cancellable=true)
    private static void vector$flash(float fuse,CallbackInfoReturnable<Boolean> ci){
        if(QuietTnt.flash())ci.setReturnValue(false);
    }
}
