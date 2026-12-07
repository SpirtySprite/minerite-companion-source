package kiru.swing.mixin;
import kiru.swing.hud.PlayerStatusHud;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Hud.class,remap=false)
public abstract class PlayerStatusMixin {
    @Unique private boolean companion$shiftName;
    @Inject(method="extractPlayerHealth",at=@At("HEAD"),cancellable=true)
    private void companion$status(GuiGraphicsExtractor g,CallbackInfo ci){if(PlayerStatusHud.active()){ci.cancel();}}
    @Inject(method="extractVehicleHealth",at=@At("HEAD"),cancellable=true)
    private void companion$mount(GuiGraphicsExtractor g,CallbackInfo ci){if(PlayerStatusHud.active())ci.cancel();}
    @Redirect(method="extractHotbarAndDecorations",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;I)V"))
    private void companion$level(GuiGraphicsExtractor g,Font font,int level){if(!PlayerStatusHud.active())ContextualBar.extractExperienceLevel(g,font,level);}
    @Redirect(method="extractHotbarAndDecorations",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void companion$barBackground(ContextualBar bar,GuiGraphicsExtractor g,DeltaTracker dt){PlayerStatusHud.contextual(bar,g,dt,true);}
    @Redirect(method="extractHotbarAndDecorations",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void companion$bar(ContextualBar bar,GuiGraphicsExtractor g,DeltaTracker dt){PlayerStatusHud.contextual(bar,g,dt,false);}
    @Inject(method="extractSelectedItemName",at=@At("HEAD"))
    private void companion$name(GuiGraphicsExtractor g,CallbackInfo ci){companion$shiftName=PlayerStatusHud.visible()&&!kiru.swing.hud.HudLayout.panel(kiru.swing.hud.HudLayout.Widget.STATUS).positioned;if(companion$shiftName){g.pose().pushMatrix();g.pose().translate(0,Math.min(0,PlayerStatusHud.top(g)-g.guiHeight()+47));}}
    @Inject(method="extractSelectedItemName",at=@At("RETURN"))
    private void companion$nameEnd(GuiGraphicsExtractor g,CallbackInfo ci){if(companion$shiftName){g.pose().popMatrix();companion$shiftName=false;}}
}
