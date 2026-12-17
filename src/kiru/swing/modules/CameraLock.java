package kiru.swing.modules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import com.mojang.blaze3d.platform.InputConstants;
public final class CameraLock {
 private static KeyMapping key;
 private static Object level,player;
 private static boolean captured;
 private static float yaw,pitch;
 public static CameraLockSettings settings(){return ModuleSettings.data.cameraLock;}
 public static void initialize(KeyMapping.Category category){key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.camera_lock",InputConstants.KEY_V,category));}
 public static String binding(){return key==null?"V":key.getTranslatedKeyMessage().getString();}
 public static boolean active(){var mc=Minecraft.getInstance();return RemoteModules.allowed("cameralock")&&settings().enabled&&mc.level!=null&&mc.player!=null&&mc.player.isAlive()&&(settings().horizontal||settings().vertical);}
 public static void enabled(boolean value){settings().enabled=value;captured=false;if(value&&active())captureTarget();ModuleSettings.save();}
 public static void reset(){captured=false;level=null;player=null;}
 public static void capture(){var mc=Minecraft.getInstance();if(mc.player==null)return;yaw=mc.player.getYRot();pitch=mc.player.getXRot();captured=true;level=mc.level;player=mc.player;settings().target.yaw=yaw;settings().target.pitch=pitch;settings().target.configured=true;settings().target.sanitize();ModuleSettings.save();}
 private static void captureTarget(){var s=settings();s.sanitize();if(s.useSaved&&s.target.configured){yaw=(float)s.target.yaw;pitch=(float)s.target.pitch;captured=true;level=Minecraft.getInstance().level;player=Minecraft.getInstance().player;}else capture();apply();}
 public static boolean automatedView(){return AutoTnt.active()||AutoMining.optimising()||OreSweep.driving();}
 public static void tick(){
  var mc=Minecraft.getInstance();
  while(key!=null&&key.consumeClick())if(mc.player!=null&&mc.gui.screen()==null&&RemoteModules.allowed("cameralock"))enabled(!settings().enabled);
  if(!active()){reset();return;}
  if(automatedView()){reset();return;}
  if(!captured||level!=mc.level||player!=mc.player)captureTarget();
  apply();
 }
 private static void apply(){var mc=Minecraft.getInstance();if(!active()||!captured||automatedView())return;
  if(settings().horizontal){mc.player.setYRot(yaw);mc.player.yRotO=yaw;mc.player.yHeadRot=yaw;mc.player.yHeadRotO=yaw;}
  if(settings().vertical){mc.player.setXRot(pitch);mc.player.xRotO=pitch;}
 }
 public static double mouse(boolean horizontal,double amount){return active()&&(horizontal?settings().horizontal:settings().vertical)?0:amount;}
 private CameraLock(){}
}
