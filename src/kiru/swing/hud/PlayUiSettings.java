package kiru.swing.hud;

import java.util.LinkedHashMap;
import java.util.Map;
import kiru.swing.modules.ModuleSettings;

public final class PlayUiSettings {
    public boolean inventory=true,inventoryPlayer=true,recipeSidebar=true;
    public boolean shulkerPreview=true;
    public NameplateSettings nameplates=new NameplateSettings();
    public PlayerStatusSettings status=new PlayerStatusSettings();
    public CrosshairSettings crosshair=new CrosshairSettings();
    public double inventoryOpacity=.94;
    public boolean tab=true,hotbar=true,tabHeader=true,tabFooter=true,tabPing=true;
    public boolean hotbarRounded=true,hotbarCounts=true,hotbarAnimate=true,hotbarOffhand=true;
    public double tabOpacity=.94,hotbarOpacity=.85;
    public int hotbarGap=3,hotbarSize=22;
    public void sanitize(){
        if(nameplates==null)nameplates=new NameplateSettings();nameplates.sanitize();
        if(status==null)status=new PlayerStatusSettings();status.sanitize();
        if(crosshair==null)crosshair=new CrosshairSettings();crosshair.sanitize();
        inventoryOpacity=Math.clamp(Double.isFinite(inventoryOpacity)?inventoryOpacity:.94,.3,1);
        tabOpacity=Math.clamp(Double.isFinite(tabOpacity)?tabOpacity:.94,.2,1);
        hotbarOpacity=Math.clamp(Double.isFinite(hotbarOpacity)?hotbarOpacity:.85,0,1);
        hotbarGap=Math.clamp(hotbarGap,0,8);hotbarSize=Math.clamp(hotbarSize,20,26);
    }
    public static PlayUiSettings get(){return ModuleSettings.data.playUi;}
    public static void save(){get().sanitize();kiru.swing.web.WebHud.invalidate();ModuleSettings.save();}
}
