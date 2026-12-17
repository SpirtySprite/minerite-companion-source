package fr.minerite.uilab.bench;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=net.minecraft.client.renderer.GameRenderer.class,remap=false)
public abstract class FrameMixin {
    @Inject(method="render",at=@At("RETURN"))
    private void bench$frame(CallbackInfo ci){fr.minerite.uilab.FrameBench.frame();}
}
