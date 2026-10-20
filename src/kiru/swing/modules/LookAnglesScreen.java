package kiru.swing.modules;
import kiru.swing.hud.SettingsScreen;
import java.util.Locale;
public final class LookAnglesScreen extends SettingsScreen {
 private String yaw,pitch;
 public LookAnglesScreen(){super("Saved angles","Restore your view with "+LookAngles.binding());var t=ModuleSettings.data.viewTarget;var p=net.minecraft.client.Minecraft.getInstance().player;yaw=fmt(t.configured?t.yaw:p==null?0:ViewTarget.wrapYaw(p.getYRot()));pitch=fmt(t.configured?t.pitch:p==null?0:p.getXRot());}
 @Override protected void describe(){
  group("Target");field("Yaw","Horizontal direction",()->yaw,v->{yaw=v;message="Target not saved";});field("Pitch","-90 up / 0 level / 90 down",()->pitch,v->{pitch=v;message="Target not saved";});
  action("Capture current view","Copy both angles from your camera",()->"Capture",()->{var p=net.minecraft.client.Minecraft.getInstance().player;if(p!=null){yaw=fmt(ViewTarget.wrapYaw(p.getYRot()));pitch=fmt(p.getXRot());message="Save to keep this target";}});
  action("Save target","Keep these angles for the shortcut",()->"Save",()->save());
  action("Apply target now","Save, close the menu and restore your view",()->"Apply",()->{if(save()){LookAngles.apply();minecraft.gui.setScreen(null);}});
  group("Shortcut");toggle("Enable angle shortcut","Current binding: "+LookAngles.binding(),()->ModuleSettings.data.viewAnglesEnabled,()->{ModuleSettings.data.viewAnglesEnabled=!ModuleSettings.data.viewAnglesEnabled;ModuleSettings.save();});
 }
 private boolean save(){try{double a=Double.parseDouble(yaw.strip().replace(',','.')),b=Double.parseDouble(pitch.strip().replace(',','.'));if(!Double.isFinite(a)||!Double.isFinite(b))throw new NumberFormatException();var t=ModuleSettings.data.viewTarget;t.yaw=a;t.pitch=b;t.configured=true;t.sanitize();yaw=fmt(t.yaw);pitch=fmt(t.pitch);ModuleSettings.save();message="Target saved / press "+LookAngles.binding();return true;}catch(NumberFormatException e){message="Enter valid numbers for both angles";return false;}}
 @Override protected String defaultStatus(){return "Après modification des angles, cliquez sur Enregistrer";}
 private static String fmt(double v){return String.format(Locale.ROOT,"%.3f",v);}
}
