package kiru.swing.mixin;

import kiru.swing.ui.ShulkerPreview;
import kiru.swing.ui.TooltipPainter;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AbstractContainerScreen.class,remap=false)
public abstract class ShulkerPreviewContainerMixin {
    @Shadow protected Slot hoveredSlot;
    @Inject(method="extractTooltip",at=@At("HEAD"),cancellable=true)
    private void companion$containerTooltip(GuiGraphicsExtractor graphics,int x,int y,CallbackInfo ci){
        ItemStack item=hoveredSlot==null?ItemStack.EMPTY:hoveredSlot.getItem();
        if(ShulkerPreview.offer(item,x,y)){ci.cancel();return;}
        TooltipPainter.item(item);
    }
}
