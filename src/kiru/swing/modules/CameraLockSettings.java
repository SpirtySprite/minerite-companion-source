package kiru.swing.modules;
public final class CameraLockSettings {
 public boolean enabled;
 public boolean horizontal=true,vertical=true,useSaved;
 public ViewTarget target=new ViewTarget();
 public void sanitize(){if(target==null)target=new ViewTarget();target.sanitize();}
}
