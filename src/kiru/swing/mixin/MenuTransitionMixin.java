package kiru.swing.mixin;
import kiru.swing.ui.MenuTransitions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Gui.class,remap=false)
public abstract class MenuTransitionMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow @Final private GuiRenderState guiRenderState;
    @Shadow public abstract Screen screen();
    @Inject(method="setScreen",at=@At("RETURN"))
    private void companion$change(Screen next,CallbackInfo ci){MenuTransitions.changed(screen());kiru.swing.ui.ShulkerPreview.changed(screen());}
    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void companion$overlay(DeltaTracker delta,boolean renderLevel,boolean tick,CallbackInfo ci){
        MenuTransitions.overlay(new GuiGraphicsExtractor(minecraft,guiRenderState,0,0));
    }
}
