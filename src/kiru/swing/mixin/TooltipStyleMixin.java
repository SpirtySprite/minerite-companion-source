package kiru.swing.mixin;
import java.util.List;
import kiru.swing.ui.TooltipPainter;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=GuiGraphicsExtractor.class,remap=false)
public abstract class TooltipStyleMixin {
    @Inject(method="setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V",at=@At("HEAD"),cancellable=true)
    private void companion$item(Font font,ItemStack stack,int x,int y,CallbackInfo ci){if(kiru.swing.ui.ShulkerPreview.offer(stack,x,y)){ci.cancel();return;}TooltipPainter.item(stack);}
    @Inject(method="setTooltipForNextFrameInternal",at=@At("HEAD"),cancellable=true)
    private void companion$modalTooltip(Font font,List<ClientTooltipComponent> lines,int x,int y,ClientTooltipPositioner positioner,Identifier style,boolean override,CallbackInfo ci){if(kiru.swing.ui.ShulkerPreview.suppressRegistration())ci.cancel();}
    @Inject(method="tooltip",at=@At("HEAD"),cancellable=true)
    private void companion$tooltip(Font font,List<ClientTooltipComponent> lines,int x,int y,ClientTooltipPositioner positioner,Identifier style,CallbackInfo ci){if(kiru.swing.ui.ShulkerPreview.suppressTooltip()||TooltipPainter.draw((GuiGraphicsExtractor)(Object)this,font,lines,x,y))ci.cancel();}
    @Inject(method="extractDeferredElements",at=@At("RETURN"))
    private void companion$clear(int mx,int my,float dt,CallbackInfo ci){TooltipPainter.resetItem();}
    @ModifyVariable(method="text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",at=@At("HEAD"),argsOnly=true,ordinal=2)
    private int companion$fade(int color){return TooltipPainter.alpha>=1?color:kiru.swing.hud.UiTheme.alpha(color,TooltipPainter.alpha);}
}
