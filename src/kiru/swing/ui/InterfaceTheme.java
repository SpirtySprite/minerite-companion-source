package kiru.swing.ui;

import kiru.swing.hud.UiTheme;
import kiru.swing.front.FrontTheme;
import kiru.swing.modules.ModuleSettings;

public final class InterfaceTheme {
    public static void apply(){
        if(ModuleSettings.data.interfaceUi==null)ModuleSettings.data.interfaceUi=new UiOptions();
        var s=ModuleSettings.data.interfaceUi;s.sanitize();UiOptions.current=s;
        UiTheme.TEXT=FrontTheme.TEXT=s.text();UiTheme.MUTED=FrontTheme.MUTED=s.muted();
        UiTheme.LINE=FrontTheme.LINE=s.line();UiTheme.ACCENT=s.accentColor();UiTheme.GOLD=s.light()?0xFF805B17:0xFFF0D096;
    }
    public static void save(){apply();ModuleSettings.save();}
    private InterfaceTheme(){}
}
