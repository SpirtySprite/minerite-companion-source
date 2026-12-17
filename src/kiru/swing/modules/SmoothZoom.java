package kiru.swing.modules;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
public final class SmoothZoom {
    private static KeyMapping key;
    private static final ZoomModel model=new ZoomModel();
    private static Object player;
    public static ZoomSettings settings(){return ModuleSettings.data.zoom;}
    public static void initialize(KeyMapping.Category category){key=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector.zoom",com.mojang.blaze3d.platform.InputConstants.KEY_C,category));}
    public static String binding(){return key==null?"C":key.getTranslatedKeyMessage().getString();}
    private static boolean held(){
        var mc=Minecraft.getInstance();if(!RemoteModules.allowed("zoom")||key==null||!settings().enabled||mc.player==null||mc.level==null||mc.gui.screen()!=null||!mc.isWindowActive()||!mc.mouseHandler.isMouseGrabbed()||!mc.player.isAlive())return false;
        var bound=KeyMappingHelper.getBoundKeyOf(key);if(bound.getValue()<0)return false;
        return bound.getType()==InputConstants.Type.MOUSE?kiru.swing.compat.NativeInput.mouseButton(mc.getWindow().handle(),bound.getValue())==1:kiru.swing.compat.NativeInput.keyDown(mc.getWindow(),bound.getValue());
    }
    public static double magnification(){var mc=Minecraft.getInstance();long now=System.nanoTime();if(player!=mc.player){player=mc.player;model.reset(now,settings());}return model.update(held(),now,settings());}
    public static float fov(float original){return ZoomModel.fov(original,magnification());}
    public static boolean scroll(double amount){boolean down=held();magnification();if(!down||!settings().scroll)return false;model.scroll(amount,settings());return true;}
    public static double sensitivity(){return settings().scaleSensitivity?1/magnification():1;}
}
