package kiru.swing.ui;

import kiru.swing.hud.UiTheme;
import kiru.swing.front.FrontTheme;
import kiru.swing.modules.ModuleSettings;

public final class InterfaceTheme {
    public static void apply(){
        if(ModuleSettings.data.interfaceUi==null)ModuleSettings.data.interfaceUi=new UiOptions();
        var s=ModuleSettings.data.interfaceUi;s.sanitize();s=kiru.swing.addons.AddonManager.appearance(s);s.sanitize();UiOptions.current=s;
        UiTheme.TEXT=FrontTheme.TEXT=s.text();UiTheme.MUTED=FrontTheme.MUTED=s.muted();
        UiTheme.LINE=FrontTheme.LINE=s.line();UiTheme.ACCENT=s.accentColor();UiTheme.GOLD=s.light()?0xFF805B17:0xFFF0D096;
    }
    public static void save(){
        if(UiOptions.current!=ModuleSettings.data.interfaceUi){
            var gson=new com.google.gson.Gson();var base=gson.toJsonTree(ModuleSettings.data.interfaceUi).getAsJsonObject();
            var expected=gson.toJsonTree(kiru.swing.addons.AddonManager.appearance(ModuleSettings.data.interfaceUi)).getAsJsonObject();
            var edited=gson.toJsonTree(UiOptions.current).getAsJsonObject();
            for(var entry:edited.entrySet())if(!entry.getValue().equals(expected.get(entry.getKey())))base.add(entry.getKey(),entry.getValue());
            ModuleSettings.data.interfaceUi=gson.fromJson(base,UiOptions.class);
        }
        apply();ModuleSettings.save();
    }
    private InterfaceTheme(){}
}
