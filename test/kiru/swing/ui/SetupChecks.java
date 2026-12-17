package kiru.swing.ui;
public final class SetupChecks {
 public static void main(String[] args){
  for(var preset:java.util.List.of(SetupPresets.ESSENTIAL,SetupPresets.COMFORT)){
   if(!preset.contains("perspective")||preset.contains("motionblur"))throw new AssertionError("Unexpected camera defaults");
   if(preset.contains("oresweep")||preset.contains("auto")||preset.contains("angles")||!kiru.swing.modules.ModuleCatalog.ORDER.containsAll(preset))throw new AssertionError("Unsafe or unknown default module");
  }
  for(int i=0;i<3;i++){
   var s=new kiru.swing.hud.HudLayout.Settings();s.session.visible=false;SetupPresets.hud(s,i);
   if(s.session.visible||s.session.x!=1||s.objectives.x!=0||s.session.scale<.4||s.session.scale>1||s.alerts.y==s.fps.y)throw new AssertionError("HUD preset lost visibility or overlaps alerts/FPS");
   if((s.style==SurfaceStyle.TEXT)!=(i==2))throw new AssertionError("Wrong HUD surface");
  }
  if(new kiru.swing.modules.ModuleSettings.Data().setupVersion!=0)throw new AssertionError("New install defaults are unsafe");
  System.out.println("SETUP_CHECKS_PASSED safe module defaults, three HUD layouts, retained visibility and initial setup state");
 }
}
