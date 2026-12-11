package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
public final class WheelSettingsScreen extends SettingsScreen {
 public WheelSettingsScreen(){super("Command wheel","Hold the wheel key, choose a slot, then release");}
 @Override protected void describe(){
  group("Wheel");toggle("Enable command wheel","Your eight server command shortcuts",()->ModuleSettings.data.commandWheel,()->{ModuleSettings.data.commandWheel=!ModuleSettings.data.commandWheel;ModuleSettings.save();});
  action("Modifier les 8 commandes","Chaque emplacement conserve son nom et sa commande",()->"Modifier",()->showGroup("1 / Top"));
  String[] directions={"Top","Top right","Right","Bottom right","Bottom","Bottom left","Left","Top left"};
  for(int i=0;i<8;i++){var entry=ModuleSettings.data.wheel.get(i);group((i+1)+" / "+directions[i]);field("Label","The name shown on this wheel slot",()->entry.label==null?"":entry.label,v->{entry.label=v;ModuleSettings.save();});field("Command","A server command, with or without /",()->entry.command==null?"":entry.command,v->{entry.command=v;ModuleSettings.save();});}
 }
 @Override public void removed(){ModuleSettings.save();}
}
