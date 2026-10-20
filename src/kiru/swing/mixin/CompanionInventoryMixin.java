package kiru.swing.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value=Gui.class,remap=false)
public abstract class CompanionInventoryMixin {
    @ModifyVariable(method="setScreen",at=@At("HEAD"),argsOnly=true)
    private Screen companion$inventory(Screen screen){
        var mc=Minecraft.getInstance();
        if(screen!=null&&screen.getClass()==InventoryScreen.class&&mc.player!=null&&kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&((kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&kiru.swing.hud.PlayUiSettings.get().inventory)||(kiru.swing.modules.RemoteModules.allowed("inventoryStyle")&&kiru.swing.hud.PlayUiSettings.get().recipeSidebar)||kiru.swing.menus.InventoryButtons.settings().enabled))
            return new kiru.swing.menus.CompanionInventoryScreen(mc.player);
        return screen;
    }
}
