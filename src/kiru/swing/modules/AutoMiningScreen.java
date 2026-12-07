package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
import java.util.Locale;
public final class AutoMiningScreen extends SettingsScreen {
 private String yaw,pitch;
 public AutoMiningScreen(){super("Auto mining","Movement and mining / "+AutoMining.binding()+" to toggle");var t=ModuleSettings.data.autoMining.target;var mc=net.minecraft.client.Minecraft.getInstance();yaw=fmt(t.configured?t.yaw:mc.player==null?0:ViewTarget.wrapYaw(mc.player.getYRot()));pitch=fmt(t.configured?t.pitch:mc.player==null?0:mc.player.getXRot());}
 @Override protected void describe(){
  var s=ModuleSettings.data.autoMining;
  group("Exécution");action("Arrêter le minage", "Arrêter immédiatement sans fermer cette interface", ()->AutoMining.active()?"Arrêter":"À l’arrêt", AutoMining::stop);
  group("Movement");toggle("Enable shortcut","Le minage et le déplacement continuent dans toutes les interfaces",()->ModuleSettings.data.autoMiningEnabled,()->{ModuleSettings.data.autoMiningEnabled=!ModuleSettings.data.autoMiningEnabled;ModuleSettings.save();});
  toggle("Walk forward",AutoMining.modeBinding()+" switches walking and sprinting",()->s.forward,()->{s.forward=!s.forward;ModuleSettings.save();});
  toggle("Hold mining input","Keep left click held while the run is active",()->s.mine,()->{s.mine=!s.mine;if(!s.mine&&net.minecraft.client.Minecraft.getInstance().gameMode!=null)net.minecraft.client.Minecraft.getInstance().gameMode.stopDestroyBlock();ModuleSettings.save();});
  group("Rendement");toggle("Optimiser les BPS","Pilote la visée dans votre direction et compare marche/sprint, sans recherche de minerais",()->s.optimiseBps,()->{s.optimiseBps=!s.optimiseBps;ModuleSettings.save();});
  info("Débit observé","Estimation des blocs confirmés à proximité du minage, sur les deux dernières secondes",AutoMining::rate);
  action("Minage intelligent","Module distinct : parcours en rangées et virages avant X/Z ±10 000",()->"Configurer",()->minecraft.gui.setScreen(new SmartMiningScreen()));
  group("Direction");toggle("Apply direction on start","Use the saved yaw and pitch when toggled",()->s.applyAngles,()->{s.applyAngles=!s.applyAngles;ModuleSettings.save();});
  field("Yaw","Horizontal direction; any finite number",()->yaw,v->{yaw=v;message="Direction not saved";});field("Pitch","-90 up / 0 level / 90 down",()->pitch,v->{pitch=v;message="Direction not saved";});
  action("Capture view","Copy your current direction",()->"Capture",()->{var p=net.minecraft.client.Minecraft.getInstance().player;if(p!=null){yaw=fmt(ViewTarget.wrapYaw(p.getYRot()));pitch=fmt(p.getXRot());message="Save direction to keep this target";}});
  action("Use saved angles","Copy the target from Saved angles",()->"Copy",()->{var t=ModuleSettings.data.viewTarget;if(t.configured){yaw=fmt(t.yaw);pitch=fmt(t.pitch);message="Save direction to keep this target";}else message="No saved angle target yet";});
  action("Save direction","Store both angles for your next run",()->"Save",()->save());
 }
 private void save(){try{double a=Double.parseDouble(yaw.strip().replace(',','.')),b=Double.parseDouble(pitch.strip().replace(',','.'));if(!Double.isFinite(a)||!Double.isFinite(b))throw new NumberFormatException();var t=ModuleSettings.data.autoMining.target;t.yaw=a;t.pitch=b;t.configured=true;t.sanitize();yaw=fmt(t.yaw);pitch=fmt(t.pitch);ModuleSettings.save();message="Direction saved";}catch(NumberFormatException e){message="Enter valid numbers for yaw and pitch";}}
 @Override protected String defaultStatus(){return "Après modification des angles, cliquez sur Enregistrer";}
 private static String fmt(double v){return String.format(Locale.ROOT,"%.3f",v);}
}
