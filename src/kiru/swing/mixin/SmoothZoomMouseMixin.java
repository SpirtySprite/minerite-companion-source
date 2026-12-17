package kiru.swing.mixin;
import kiru.swing.modules.SmoothZoom;
import kiru.swing.modules.Perspective;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=MouseHandler.class,remap=false)
public abstract class SmoothZoomMouseMixin {
    @Inject(method="handleAccumulatedMovement",at=@At("HEAD"))
    private void vector$perspective(CallbackInfo ci){Perspective.update();}
    @Inject(method="onScroll",at=@At("HEAD"),cancellable=true)
    private void companion$scroll(long window,double horizontal,double vertical,CallbackInfo ci){if(window==Minecraft.getInstance().getWindow().handle()&&SmoothZoom.scroll(vertical))ci.cancel();}
    @Redirect(method="turnPlayer",at=@At(value="INVOKE",target="Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
    private void companion$sensitivity(LocalPlayer player,double x,double y){
        double scale=SmoothZoom.sensitivity();
        if(!Perspective.turn(x*scale,y*scale))player.turn(x*scale,y*scale);
    }
}
