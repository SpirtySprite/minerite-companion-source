package kiru.swing.mixin;
import kiru.swing.ui.MenuTransitions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Screen.class,remap=false)
public abstract class MenuBoundsMixin {
    @Unique private boolean companion$motionPose;
    @Inject(method="extractRenderStateWithTooltipAndSubtitles",at=@At("HEAD"))
    private void companion$bounds(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){
        MenuTransitions.beginScreen((Screen)(Object)this,g.guiWidth(),g.guiHeight());
        companion$motionPose=MenuTransitions.enter(g,(Screen)(Object)this);
    }
    @Inject(method="extractRenderStateWithTooltipAndSubtitles",at=@At("RETURN"))
    private void companion$restore(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){if(companion$motionPose){g.pose().popMatrix();companion$motionPose=false;}}
}
