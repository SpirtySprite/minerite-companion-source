package kiru.swing.menus;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import kiru.swing.hud.PlayUiSettings;
import kiru.swing.modules.RemoteModules;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.*;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

public final class WorkstationSkin extends SimpleTexture {
    private static final Map<Identifier,Identifier> textures=new HashMap<>();

    private WorkstationSkin(Identifier source){super(source);}

    public static boolean supported(Object screen){
        return screen instanceof ItemCombinerScreen || screen instanceof AbstractFurnaceScreen
            || screen instanceof BrewingStandScreen || screen instanceof MerchantScreen || screen instanceof EnchantmentScreen
            || screen instanceof GrindstoneScreen || screen instanceof LoomScreen || screen instanceof StonecutterScreen
            || screen instanceof AbstractMountInventoryScreen || screen instanceof HopperScreen || screen instanceof DispenserScreen || screen instanceof CrafterScreen
            || screen instanceof CartographyTableScreen || screen instanceof BeaconScreen || screen instanceof CreativeModeInventoryScreen;
    }

    public static String slotRole(Object screen,int index){
        if(screen instanceof AbstractFurnaceScreen)return switch(index){case 0->"À cuire";case 1->"Combustible";case 2->"Résultat";default->"";};
        if(screen instanceof SmithingScreen)return switch(index){case 0->"Modèle";case 1->"Équipement";case 2->"Matériau";case 3->"Résultat";default->"";};
        if(screen instanceof AnvilScreen||screen instanceof GrindstoneScreen||screen instanceof CartographyTableScreen||screen instanceof MerchantScreen)
            return switch(index){case 0->"Premier objet";case 1->"Second objet";case 2->"Résultat";default->"";};
        if(screen instanceof EnchantmentScreen)return switch(index){case 0->"Équipement";case 1->"Lapis-lazuli";default->"";};
        if(screen instanceof StonecutterScreen)return switch(index){case 0->"Matériau";case 1->"Résultat";default->"";};
        if(screen instanceof LoomScreen)return switch(index){case 0->"Bannière";case 1->"Teinture";case 2->"Motif";case 3->"Résultat";default->"";};
        if(screen instanceof BrewingStandScreen)return switch(index){case 0,1,2->"Fiole "+(index+1);case 3->"Ingrédient";case 4->"Combustible";default->"";};
        return "";
    }

    public static boolean active(){
        var mc=Minecraft.getInstance();
        return mc!=null && mc.gui!=null && supported(mc.gui.screen()) && UiOptions.current.theme==UiOptions.Theme.VECTOR
            && PlayUiSettings.get().inventory && RemoteModules.allowed("inventoryStyle");
    }

    public static Identifier background(Identifier id){
        if(!id.getPath().startsWith("textures/gui/container/")||!id.getNamespace().equals("minecraft")||!active())return id;
        return textures.computeIfAbsent(id,source->{
            var generated=Identifier.parse("kiru:workstations/"+source.getPath());
            Minecraft.getInstance().getTextureManager().registerAndLoad(generated,new WorkstationSkin(source));
            return generated;
        });
    }

    @Override public TextureContents loadContents(ResourceManager manager)throws IOException{
        var contents=super.loadContents(manager);
        var image=contents.image();
        // Preserve transparency and colored artwork, including the native progress and input hints.
        // Map neutral bevels, recessed wells and plates to the Vector panel ramp.
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
            int pixel=image.getPixel(x,y),alpha=pixel>>>24,r=(pixel>>16)&255,g=(pixel>>8)&255,b=pixel&255;
            if(alpha==0||Math.max(r,Math.max(g,b))-Math.min(r,Math.min(g,b))>6)continue;
            int shade=(r+g+b)/3;
            int light=shade>=230?91:shade>=180?35:shade>=115?25:shade>=60?56:69;
            image.setPixel(x,y,(alpha<<24)|(light<<16)|((light+1)<<8)|(light+19));
        }
        return contents;
    }
}
