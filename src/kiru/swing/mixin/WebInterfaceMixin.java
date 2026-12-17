package kiru.swing.mixin;

import kiru.swing.web.WebUi;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.input.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;

@Mixin(value={Screen.class,kiru.swing.alerts.OreAlertsScreen.class,kiru.swing.menus.InventoryButtonEditorScreen.class,kiru.swing.modules.CommandWheelScreen.class,kiru.swing.hud.HudEditor.class,kiru.swing.craft.StorageScreen.class,kiru.swing.stats.DropRatesScreen.class,kiru.swing.stats.StatsScreen.class,kiru.swing.modules.KeybindScreen.class,kiru.swing.appearance.OreAppearanceScreen.class,kiru.swing.menus.InventoryIconPickerScreen.class,kiru.swing.modules.AppearanceScreen.class,kiru.swing.cosmetics.CosmeticCatalogScreen.class,kiru.swing.modules.PickaxePreviewScreen.class,TitleScreen.class,PauseScreen.class,kiru.swing.hud.SettingsScreen.class,kiru.swing.modules.HubScreen.class,kiru.swing.front.CompanionServersScreen.class,kiru.swing.wiki.WikiScreen.class,kiru.swing.update.PatchNotesScreen.class,kiru.swing.update.UpdateScreen.class,kiru.swing.craft.CraftScreen.class,kiru.swing.craft.PrestigeScreen.class,kiru.swing.front.FrontActionsScreen.class,kiru.swing.ui.ThemeGalleryScreen.class,kiru.swing.ui.FirstLaunchScreen.class,kiru.swing.appearance.ColourPickerScreen.class},remap=false,priority=1100)
public abstract class WebInterfaceMixin {
    private Screen minerite$webScreen(){return (Screen)(Object)this;}
    @Inject(method="extractRenderState",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webRender(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci){if(WebUi.render(minerite$webScreen(),g))ci.cancel();}
    @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webBackground(GuiGraphicsExtractor g,int x,int y,float dt,CallbackInfo ci){if(WebUi.active(minerite$webScreen()))ci.cancel();}
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webClick(MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci){if(WebUi.mouse(minerite$webScreen(),1,event.x(),event.y(),event.button()))ci.setReturnValue(true);}
    @Inject(method="mouseReleased",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webRelease(MouseButtonEvent event,CallbackInfoReturnable<Boolean> ci){if(WebUi.mouse(minerite$webScreen(),2,event.x(),event.y(),event.button()))ci.setReturnValue(true);}
    @Inject(method="mouseDragged",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webDrag(MouseButtonEvent event,double dx,double dy,CallbackInfoReturnable<Boolean> ci){if(WebUi.mouse(minerite$webScreen(),0,event.x(),event.y(),event.button()))ci.setReturnValue(true);}
    @Inject(method="mouseScrolled",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webWheel(double x,double y,double dx,double dy,CallbackInfoReturnable<Boolean> ci){if(WebUi.wheel(minerite$webScreen(),x,y,dx,dy))ci.setReturnValue(true);}
    @Inject(method="keyPressed",at=@At("HEAD"),cancellable=true,require=0)
    private void minerite$webKey(KeyEvent event,CallbackInfoReturnable<Boolean> ci){if(WebUi.key(minerite$webScreen(),event,true))ci.setReturnValue(true);}
    @Inject(method="removed",at=@At("HEAD"),require=0)
    private void minerite$webRemoved(CallbackInfo ci){WebUi.removed(minerite$webScreen());}
}
