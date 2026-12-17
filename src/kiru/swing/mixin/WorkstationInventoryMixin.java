package kiru.swing.mixin;

import kiru.swing.hud.PlayUiSettings;
import kiru.swing.hud.UiTheme;
import kiru.swing.modules.RemoteModules;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.RpgSurfaces;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class WorkstationInventoryMixin {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow @Final protected int imageWidth;
    @Shadow @Final protected int imageHeight;
    @Shadow protected int leftPos;
    @Shadow protected int topPos;

    @Inject(method="hasClickedOutside",at=@At("HEAD"),cancellable=true)
    private void vector$ledgerInside(double mx,double my,int left,int top,CallbackInfoReturnable<Boolean> ci){
        if(!kiru.swing.menus.WorkstationSkin.supported(this)||(Object)this instanceof CreativeModeInventoryScreen||!PlayUiSettings.get().inventory||!RemoteModules.allowed("inventoryStyle"))return;
        int w=Math.min(138,Minecraft.getInstance().getWindow().getGuiScaledWidth()-leftPos-imageWidth-14);
        int x=leftPos+imageWidth+6;
        if(w>=92&&mx>=x&&mx<x+w&&my>=topPos&&my<topPos+imageHeight)ci.setReturnValue(false);
    }

    // Work in the container's local coordinates, immediately before native labels and slot contents.
    @Inject(method="extractContents",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractLabels(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V"))
    private void vector$inventory(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){
        if(!kiru.swing.menus.WorkstationSkin.supported(this) || !PlayUiSettings.get().inventory || !RemoteModules.allowed("inventoryStyle"))return;
        var player=Minecraft.getInstance().player;
        if(player==null)return;
        var ui=UiOptions.current;
        boolean creative=(Object)this instanceof CreativeModeInventoryScreen;
        int left=Integer.MAX_VALUE,right=0,top=Integer.MAX_VALUE,bottom=0;
        for(Slot slot:menu.slots){
            if(!slot.isActive() || slot.container!=player.getInventory())continue;
            left=Math.min(left,slot.x);right=Math.max(right,slot.x+16);
            top=Math.min(top,slot.y);bottom=Math.max(bottom,slot.y+16);
        }
        if(!creative && right>left){
            UiTheme.roundedRaw(g,left-5,top-5,right-left+10,bottom-top+10,ui.tint(ClientSkin.PANEL),4);
            g.fill(left-2,bottom-19,right+2,bottom-18,ui.accentColor());
        }
        var screen=(AbstractContainerScreen<?>)(Object)this;
        int ledgerWidth=Math.min(138,g.guiWidth()-leftPos-imageWidth-14);
        boolean ledger=!creative&&ledgerWidth>=92;
        boolean web=kiru.swing.web.WebContainers.draw(g,creative?"creative":"station",ledger?screen.getTitle().getString():"",
            0,0,imageWidth+(ledger?ledgerWidth+6:0),imageHeight,ledger?ledgerWidth:0,ui.accentColor(),1,menu,0,0,mx-leftPos,my-topPos);
        if(ledger){
            int x=imageWidth+6;
            if(!web)RpgSurfaces.window(g,x,0,ledgerWidth,imageHeight,ui.accentColor(),1);
            if(!web)RpgSurfaces.landscape(g,x+2,2,ledgerWidth-4,imageHeight-4,.3f);
            if(!web)RpgSurfaces.label(g,screen.getTitle().getString(),x+9,10,ledgerWidth-18,1f,ui.text(),true);
            RpgSurfaces.rule(g,x+8,26,ledgerWidth-16,ui.accentColor());
            int rowY=36;
            int rowStep=screen instanceof BrewingStandScreen?Math.max(20,Math.min(26,(imageHeight-40)/5)):26;
            for(Slot slot:menu.slots){
                if(!slot.isActive()||slot.container==player.getInventory())continue;
                String role=kiru.swing.menus.WorkstationSkin.slotRole(this,slot.index);
                if(role.isEmpty()&&!slot.hasItem())continue;
                if(rowY+20>imageHeight-8)break;
                var stack=slot.getItem();
                if(rowStep>=24)RpgSurfaces.card(g,x+4,rowY-3,ledgerWidth-8,23,false,false,ui.accentColor());
                RpgSurfaces.slot(g,x+8,rowY-1,18,stack,false,ui.accentColor());
                if(!stack.isEmpty())g.item(stack,x+9,rowY);
                RpgSurfaces.label(g,role.isEmpty()?stack.getHoverName().getString():role,x+32,rowY,ledgerWidth-40,.87f,ui.text(),false);
                RpgSurfaces.label(g,stack.isEmpty()?"Vide":stack.getHoverName().getString()+" × "+stack.getCount(),x+32,rowY+10,ledgerWidth-40,.78f,ui.muted(),false);
                rowY+=rowStep;
            }
            if(rowY==36)RpgSurfaces.label(g,"Aucun objet",x+9,36,ledgerWidth-18,.85f,ui.muted(),false);
        }
        if(!web)for(Slot slot:menu.slots){
            if(!slot.isActive() || slot.x<0 || slot.y<0)continue;
            // Keep recipe ghosts, equipment placeholders and empty input hints drawn by the game.
            if(slot.container!=player.getInventory() && !slot.hasItem())continue;
            int x=slot.x,y=slot.y;
            RpgSurfaces.slot(g,x-1,y-1,18,slot.getItem(),mx-leftPos>=x&&mx-leftPos<x+16&&my-topPos>=y&&my-topPos<y+16,ui.accentColor());
        }
    }
}
