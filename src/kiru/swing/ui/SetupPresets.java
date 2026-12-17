package kiru.swing.ui;

import java.util.*;
import kiru.swing.hud.HudLayout;

public final class SetupPresets {
    public static final Set<String> ESSENTIAL=Set.of("session","objectives","crafting","counters","inventoryStyle","servermenus","frontmenus","zoom","perspective");
    public static final Set<String> COMFORT=Set.of("session","objectives","crafting","alerts","counters","fps","coordinates","inventoryStyle","servermenus","frontmenus","zoom","perspective","hotbar","playerstatus","chat","rarity","tab");
    public static final String[] HUD_NAMES={"Équilibré","Compact","Texte seul"};
    public static void hud(HudLayout.Settings settings,int preset){
        var panels=List.of(settings.session,settings.objectives,settings.craft,settings.alerts,settings.fps,settings.coordinates,settings.inventory,settings.balance,settings.gems,settings.prestige);
        double[][] positions={{1,0},{0,.4},{1,1},{.5,.15},{.5,0},{0,0},{.5,1},{0,.15},{0,.22},{0,.29}};
        for(int i=0;i<panels.size();i++){var p=panels.get(i);p.positioned=true;p.x=positions[i][0];p.y=positions[i][1];p.scale=preset==1?.7:.85;p.style=SurfaceStyle.INHERIT;}
        settings.session.scale=preset==1?.64:.76;
        settings.dropRows=preset==1?3:4;settings.style=preset==2?SurfaceStyle.TEXT:SurfaceStyle.SOLID;
    }
    private SetupPresets(){}
}
