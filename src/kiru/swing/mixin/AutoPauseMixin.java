package kiru.swing.mixin;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=Gui.class,remap=false)
public abstract class AutoPauseMixin {
 @Inject(method="isPausing",at=@At("RETURN"),cancellable=true)
 private void kiru$runBehindPause(CallbackInfoReturnable<Boolean> ci){if(kiru.swing.modules.AutoMining.active() || kiru.swing.modules.OreSweep.active())ci.setReturnValue(false);}
}
