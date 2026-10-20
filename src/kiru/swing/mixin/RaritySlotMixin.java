package kiru.swing.mixin;

import kiru.swing.modules.RarityOutlines;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractContainerScreen.class, remap = false)
public abstract class RaritySlotMixin implements kiru.swing.ui.TooltipSource {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;
    @Shadow protected Slot hoveredSlot;
    public kiru.swing.ui.TooltipGeometry.Rect companion$tooltipSource(){return hoveredSlot==null?null:new kiru.swing.ui.TooltipGeometry.Rect(leftPos+hoveredSlot.x-1,topPos+hoveredSlot.y-1,18,18);}
    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void kiru$raritySlot(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo callback) {
        int color = RarityOutlines.color(slot.getItem());
        
        var player=net.minecraft.client.Minecraft.getInstance().player;
        boolean selected=player!=null&&slot.container==player.getInventory()&&slot.getContainerSlot()==player.getInventory().getSelectedSlot();
        boolean hovered=mouseX>=leftPos+slot.x&&mouseX<leftPos+slot.x+16&&mouseY>=topPos+slot.y&&mouseY<topPos+slot.y+16;
        RarityOutlines.drawSlot(graphics,slot.x,slot.y,color,hovered,selected);
    }
}
