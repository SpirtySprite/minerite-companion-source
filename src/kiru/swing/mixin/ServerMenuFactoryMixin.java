package kiru.swing.mixin;

import kiru.swing.menus.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(value=MenuScreens.class,remap=false)
public abstract class ServerMenuFactoryMixin {
    @Inject(method="create",at=@At("HEAD"),cancellable=true)
    private static void kiru$factory(MenuType<?> type,Minecraft mc,int id,Component title,CallbackInfo ci){
        ServerMenus.opened(id);
        kiru.swing.modules.NoelCalendar.opened(id,title.getString(),
            type==MenuType.GENERIC_9x1||type==MenuType.GENERIC_9x2||type==MenuType.GENERIC_9x3
            ||type==MenuType.GENERIC_9x4||type==MenuType.GENERIC_9x5||type==MenuType.GENERIC_9x6);
        if(mc.player!=null&&type==MenuType.SHULKER_BOX&&kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&kiru.swing.hud.PlayUiSettings.get().inventory){
            var menu=new ShulkerBoxMenu(id,mc.player.getInventory());
            mc.player.containerMenu=menu;
            mc.gui.setScreen(new RpgStorageScreen<>(menu,mc.player.getInventory(),title,3,kiru.swing.ui.RpgSurfaces.ENDER,title.getString()));
            ci.cancel();return;
        }
        if(mc.player!=null&&kiru.swing.modules.NoelCalendar.openFor(id)&&ServerMenus.settings().enabled
            &&kiru.swing.modules.RemoteModules.allowed("servermenus")){
            var menu=(ChestMenu)type.create(id,mc.player.getInventory());
            mc.player.containerMenu=menu;
            mc.gui.setScreen(new NoelCalendarScreen(menu,mc.player.getInventory(),title));
            ci.cancel();return;
        }
        if(!ServerMenus.eligible()||mc.player==null)return;
        var kind=ServerMenus.initialKind(title.getString());
        boolean crafting=type==MenuType.CRAFTING&&ServerMenus.settings().crafting;
        boolean chest=type==MenuType.GENERIC_9x1||type==MenuType.GENERIC_9x2||type==MenuType.GENERIC_9x3
            ||type==MenuType.GENERIC_9x4||type==MenuType.GENERIC_9x5||type==MenuType.GENERIC_9x6;
        if(!crafting&&!(chest&&(kind==MenuRules.Kind.SELL||kind==MenuRules.Kind.ENDER_CHEST)))return;
        var menu=type.create(id,mc.player.getInventory());
        Screen screen=crafting?new KiruCraftingScreen((CraftingMenu)menu,mc.player.getInventory(),title)
            :new KiruStorageScreen((ChestMenu)menu,mc.player.getInventory(),title,kind);
        ServerMenus.claim(id);mc.player.containerMenu=menu;mc.gui.setScreen(screen);ci.cancel();
    }
}
