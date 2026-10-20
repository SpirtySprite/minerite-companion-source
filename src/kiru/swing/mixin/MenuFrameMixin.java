package kiru.swing.mixin;
import kiru.swing.ui.MenuTransitions;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=GameRenderer.class,remap=false)
public abstract class MenuFrameMixin {
    @Inject(method="render",at=@At("RETURN"))
    private void companion$present(DeltaTracker delta,boolean tick,CallbackInfo ci){MenuTransitions.presented();}
}
