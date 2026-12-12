package kiru.swing.mixin;

import kiru.swing.menus.InventoryRecipes;
import kiru.swing.hud.PlayUiSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value=CreativeModeInventoryScreen.class,remap=false)
public abstract class CreativeInventoryRecipesMixin extends AbstractContainerScreen<AbstractContainerMenu> implements InventoryRecipes.Host {
    @Unique private InventoryRecipes companion$recipes;
    @Unique private kiru.swing.menus.InventoryButtons companion$buttons;
    @Override public InventoryRecipes companionRecipeBrowser(){return companion$recipes;}
    @Unique private int companion$mx,companion$my;
    protected CreativeInventoryRecipesMixin(AbstractContainerMenu menu,Inventory inventory,Component title){super(menu,inventory,title,195,136);}
    @Inject(method="init",at=@At("RETURN"))
    private void companion$init(CallbackInfo ci){
        companion$buttons=new kiru.swing.menus.InventoryButtons(this);
        var previous=companion$recipes;
        companion$recipes=null;if(!(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&kiru.swing.hud.PlayUiSettings.get().recipeSidebar))return;
        int shift=Math.min(0,width-leftPos-imageWidth-18-88);shift=Math.max(4-leftPos,shift);
        if(shift!=0){leftPos+=shift;for(var child:children())if(child instanceof AbstractWidget widget)widget.setX(widget.getX()+shift);}
        int x=leftPos+imageWidth+10,w=width-x-6,y=Math.max(6,topPos-30);
        if(w<60)return;
        companion$recipes=new InventoryRecipes(x,y,w,height-y-6,leftPos+imageWidth+2);
        companion$recipes.restore(previous);
        addWidget(companion$recipes.search);
        if(companion$recipes.search.isFocused())setFocused(companion$recipes.search);
    }
    @ModifyVariable(method="extractRenderState",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int companion$mouseX(int x){companion$mx=x;return companion$recipes!=null&&companion$recipes.modal()?Integer.MIN_VALUE:x;}
    @ModifyVariable(method="extractRenderState",at=@At("HEAD"),argsOnly=true,ordinal=1)
    private int companion$mouseY(int y){companion$my=y;return companion$recipes!=null&&companion$recipes.modal()?Integer.MIN_VALUE:y;}
    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void companion$draw(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){if(companion$recipes!=null)companion$recipes.draw(g,companion$mx,companion$my,dt);if(companion$buttons!=null)companion$buttons.draw(g,companion$mx,companion$my,leftPos,topPos,new kiru.swing.menus.InventoryButtonGeometry.Box(leftPos-6,topPos-30,imageWidth+12,imageHeight+48),companion$recipes==null?null:companion$recipes.bounds(),companion$recipes!=null&&companion$recipes.modal());}
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void companion$click(MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci){
        if(companion$buttons!=null&&!(companion$recipes!=null&&companion$recipes.modal())&&companion$buttons.click(event,!menu.getCarried().isEmpty())){ci.setReturnValue(true);return;}
        if(companion$recipes!=null&&companion$recipes.click(event,twice)){setFocused(companion$recipes.search.isFocused()?companion$recipes.search:null);ci.setReturnValue(true);}
    }
    @Inject(method="mouseScrolled",at=@At("HEAD"),cancellable=true)
    private void companion$scroll(double x,double y,double dx,double dy,CallbackInfoReturnable<Boolean> ci){if(companion$recipes!=null&&companion$recipes.wheel(x,y,dy))ci.setReturnValue(true);}
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void companion$release(MouseButtonEvent event,CallbackInfoReturnable<Boolean> ci){if(companion$recipes!=null&&(companion$recipes.release(event)||companion$recipes.modal()||companion$recipes.contains(event.x(),event.y()))||companion$buttons!=null&&companion$buttons.contains(event.x(),event.y()))ci.setReturnValue(true);}
    @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true)
    private void companion$drag(MouseButtonEvent event,double dx,double dy,CallbackInfoReturnable<Boolean> ci){if(companion$buttons!=null&&companion$buttons.contains(event.x(),event.y())||companion$recipes!=null&&(companion$recipes.ownsPress(event)||companion$recipes.modal()||companion$recipes.contains(event.x(),event.y())))ci.setReturnValue(true);}
    @Inject(method="hasClickedOutside",at=@At("HEAD"),cancellable=true)
    private void companion$outside(double x,double y,int left,int top,CallbackInfoReturnable<Boolean> ci){if(companion$buttons!=null&&companion$buttons.contains(x,y))ci.setReturnValue(false);}
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void companion$key(KeyEvent event,CallbackInfoReturnable<Boolean> ci){
        if(companion$recipes!=null&&companion$recipes.key(event)){
            setFocused(companion$recipes.search.isFocused()?companion$recipes.search:null);
            ci.setReturnValue(true);
        }
    }
    @Inject(method="charTyped",at=@At("HEAD"),cancellable=true)
    private void companion$type(CharacterEvent event,CallbackInfoReturnable<Boolean> ci){if(companion$recipes!=null&&companion$recipes.search.isFocused()){companion$recipes.search.charTyped(event);ci.setReturnValue(true);}}
}
