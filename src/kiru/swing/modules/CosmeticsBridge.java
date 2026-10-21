package kiru.swing.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;


public final class CosmeticsBridge {
    private static boolean shortcutsChecked;
    private static Object restrictedSetting,previousManagement;
    private static void policy(){
        if(!available()||RemoteModules.allowed("cosmetics")&&restrictedSetting==null)return;
        try{
            var type=Class.forName("cc.cosmetica.cosmetica.settings.Setting");
            var manage=type.getDeclaredMethod("parentManage",Object.class);manage.setAccessible(true);
            if(!RemoteModules.allowed("cosmetics")){
                var setting=Class.forName("cc.cosmetica.cosmetica.settings.CosmeticaSettings").getField("SHOW_ACCESSORIES").get(null);
                if(restrictedSetting==null){var field=type.getDeclaredField("parentManagedValue");field.setAccessible(true);previousManagement=field.get(setting);restrictedSetting=setting;}
                manage.invoke(setting,false);
            }else if(restrictedSetting!=null){manage.invoke(restrictedSetting,previousManagement);restrictedSetting=null;previousManagement=null;}
        }catch(ReflectiveOperationException|LinkageError failure){if(restrictedSetting!=null)fail(failure);}
    }
    public static String error="";
    public static boolean available(){return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("cosmetica");}
    public static void tick(){
        policy();
        if(shortcutsChecked||!available())return;
        shortcutsChecked=true;
        try{
            var type=Class.forName("cc.cosmetica.cosmetica.Keybinds");
            for(String field:new String[]{"CUSTOMISE","SELECT_OUTFIT","SNIPE"}){
                var key=(KeyMapping)type.getField(field).get(null);var bound=KeyMappingHelper.getBoundKeyOf(key);
                int defaultValue=field.equals("CUSTOMISE")?InputConstants.KEY_RSHIFT:field.equals("SELECT_OUTFIT")?InputConstants.KEY_GRAVE:InputConstants.MOUSE_BUTTON_MIDDLE;
                var defaultType=field.equals("SNIPE")?InputConstants.Type.MOUSE:kiru.swing.compat.MinecraftAccess.keyboardType();
                if(bound.getType()==defaultType&&bound.getValue()==defaultValue)key.setKey(InputConstants.UNKNOWN);
            }
            KeyMapping.resetMapping();
        }catch(ReflectiveOperationException|LinkageError e){fail(e);}
    }
    public static boolean accessories(){
        try{Object setting=Class.forName("cc.cosmetica.cosmetica.settings.CosmeticaSettings").getField("SHOW_ACCESSORIES").get(null);return (Boolean)Class.forName("cc.cosmetica.cosmetica.settings.Setting").getMethod("get").invoke(setting);}
        catch(ReflectiveOperationException|LinkageError e){return false;}
    }
    public static void toggleAccessories(){
        if(!RemoteModules.allowed("cosmetics"))return;
        try{Object setting=Class.forName("cc.cosmetica.cosmetica.settings.CosmeticaSettings").getField("SHOW_ACCESSORIES").get(null);Class.forName("cc.cosmetica.cosmetica.settings.Setting").getMethod("set",Object.class).invoke(setting,!accessories());}
        catch(ReflectiveOperationException|LinkageError e){fail(e);}
    }
    public static void openCatalogue(Screen parent){
        if(!RemoteModules.allowed("cosmetics"))return;
        error="";
        if(!available()){error="Le catalogue de cosmétiques n’est pas chargé";return;}
        try{var home=Class.forName("cc.cosmetica.cosmetica.gui.HomeScreen").getField("ID").get(null);
            var screen=(Screen)Class.forName("cc.cosmetica.kupe.api.Screens").getMethod("getMinecraftScreen",Class.forName("cc.cosmetica.kupe.api.ResourceKey"),Screen.class).invoke(null,home,parent);
            if(screen==null)throw new IllegalStateException("Cosmetica returned no catalogue screen");
            Minecraft.getInstance().gui.setScreen(screen);
        }catch(ReflectiveOperationException|LinkageError|RuntimeException e){fail(e);Minecraft.getInstance().gui.setScreen(parent);}
    }
    private static void fail(Throwable e){
        while(e instanceof java.lang.reflect.InvocationTargetException&&e.getCause()!=null)e=e.getCause();
        error="Impossible d’ouvrir les cosmétiques · détails dans latest.log";
        System.getLogger("KiruCosmetics").log(System.Logger.Level.WARNING,error,e);
    }
}
