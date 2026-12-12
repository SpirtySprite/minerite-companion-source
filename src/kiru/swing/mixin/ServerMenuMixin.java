package kiru.swing.mixin;

import kiru.swing.menus.ServerMenuView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=AbstractContainerScreen.class,remap=false)
public abstract class ServerMenuMixin extends Screen implements kiru.swing.menus.StyledMenuAccess {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected abstract void slotClicked(Slot slot,int index,int button,ContainerInput input);
    @Unique private ServerMenuView kiru$menuView;
    protected ServerMenuMixin(Component title){super(title);}
    @Override public boolean kiru$styledActive(){var view=kiru$view();boolean active=view!=null&&view.active();if(active&&view.searchBox().isFocused())setFocused(view.searchBox());return active;}
    @Unique private ServerMenuView kiru$view(){
        if((Object)this instanceof kiru.swing.menus.KiruStorageScreen)return null;
        if(kiru$menuView==null&&menu instanceof ChestMenu chest){
            kiru$menuView=new ServerMenuView(chest,getTitle(),this::slotClicked,this::onClose);
            kiru$menuView.searchFields().forEach(this::addWidget);
            if(kiru$menuView.searchBox().isFocused())setFocused(kiru$menuView.searchBox());
        }
        return kiru$menuView;
    }
    @Inject(method="onClose",at=@At("HEAD"))
    private void kiru$cancelAuction(CallbackInfo ci){kiru.swing.menus.AuctionBrowser.close();}
    @Inject(method="containerTick",at=@At("HEAD"))
    private void kiru$menuTick(CallbackInfo ci){var view=kiru$view();if(view!=null&&view.active())view.tick();}
    @Inject(method={"onClose","removed"},at=@At("HEAD"))
    private void kiru$closing(CallbackInfo ci){kiru.swing.modules.NoelCalendar.closed(menu.containerId);if(kiru$menuView!=null)kiru$menuView.closing();}
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true)
    private void kiru$menuRender(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){
        var view=kiru$view();
        if(view!=null&&view.active()){if(view.searchBox().isFocused())setFocused(view.searchBox());view.render(g,mx,my,dt,width,height);kiru.swing.modules.NoelCalendar.draw(g,menu.containerId,width,height);ci.cancel();}
        else if(view!=null)view.searchBox().setFocused(false);
    }
    @Inject(method="extractRenderState",at=@At("RETURN"))
    private void companion$noelCodes(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){
        if((Object)this instanceof kiru.swing.menus.NoelCalendarScreen calendar&&calendar.journalVisible())return;
        if(kiru$menuView==null||!kiru$menuView.active())kiru.swing.modules.NoelCalendar.draw(g,menu.containerId,width,height);
    }
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void kiru$menuClick(MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci){
        var view=kiru$view();if(view!=null&&view.click(event,twice)){setFocused(view.searchBox().isFocused()?view.searchBox():null);ci.setReturnValue(true);}
    }
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true)
    private void kiru$menuRelease(MouseButtonEvent event,CallbackInfoReturnable<Boolean> ci){
        if(kiru$menuView!=null&&kiru$menuView.active())ci.setReturnValue(true);
    }
    @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true)
    private void kiru$menuDrag(MouseButtonEvent event,double dx,double dy,CallbackInfoReturnable<Boolean> ci){
        if(kiru$menuView!=null&&kiru$menuView.active())ci.setReturnValue(true);
    }
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true)
    private void kiru$menuKey(KeyEvent event,CallbackInfoReturnable<Boolean> ci){
        var view=kiru$view();if(view==null)return;
        if(view.key(event.key(),event.hasControlDown(),event.hasAltDown())){ci.setReturnValue(true);return;}
        if(view.active()){
            if(view.searchBox().isFocused()){view.searchBox().keyPressed(event);ci.setReturnValue(true);}
            else if(event.key()==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE||minecraft.options.keyInventory.matches(event)){onClose();ci.setReturnValue(true);}
            else ci.setReturnValue(true);
        }
    }
    @Override public boolean keyReleased(KeyEvent event){
        if(kiru$menuView!=null)kiru$menuView.releaseKey(event.key());
        return super.keyReleased(event);
    }
    @Inject(method="mouseScrolled",at=@At("HEAD"),cancellable=true)
    private void kiru$menuScroll(double x,double y,double horizontal,double vertical,CallbackInfoReturnable<Boolean> ci){
        if(kiru$menuView!=null&&kiru$menuView.scroll(x,y,vertical))ci.setReturnValue(true);
    }
    @Inject(method="init",at=@At("RETURN"))
    private void kiru$menuInit(CallbackInfo ci){if(kiru$menuView!=null)kiru$menuView.searchFields().forEach(this::addWidget);}
}
