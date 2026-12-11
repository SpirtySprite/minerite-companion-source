package kiru.swing.menus;

import kiru.swing.ui.RpgSurfaces;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;

public final class KiruStorageScreen extends RpgStorageScreen<ChestMenu> {
    public KiruStorageScreen(ChestMenu menu,Inventory inventory,Component title,MenuRules.Kind kind){
        super(menu,inventory,title,menu.getRowCount(),kind==MenuRules.Kind.ENDER_CHEST?RpgSurfaces.ENDER:RpgSurfaces.GOLD,kind.title);
    }
}
