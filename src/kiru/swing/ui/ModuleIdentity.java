package kiru.swing.ui;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** One authored icon/color catalogue for the browser, native UI and gameplay HUD. */
public final class ModuleIdentity {
    private static final JsonObject DEFINITIONS=load();
    private static JsonObject load(){
        try(var stream=ModuleIdentity.class.getResourceAsStream("/assets/kiru/ui/module-identities.json")){
            if(stream==null)throw new IllegalStateException("Module identities are missing");
            return JsonParser.parseString(new String(stream.readAllBytes(),StandardCharsets.UTF_8)).getAsJsonObject();
        }catch(java.io.IOException failure){throw new IllegalStateException(failure);}
    }
    public static String script(){return "window.vectorIdentities="+DEFINITIONS+";";}
    public static boolean known(String id){return DEFINITIONS.has(id);}
    private static JsonObject definition(String id){return DEFINITIONS.has(id)?DEFINITIONS.getAsJsonObject(id):DEFINITIONS.getAsJsonObject("extensions");}
    public static int color(String id){return 0xff000000|Integer.parseInt(definition(id).get("color").getAsString(),16);}
    public static String hex(String id){return "#"+definition(id).get("color").getAsString();}
    public static String widgetId(kiru.swing.hud.HudLayout.Widget widget){return switch(widget){case CRATE_LOOT->"crates";case CRAFT->"crafting";case STATUS->"playerstatus";case BALANCE->"hud_balance";case GEMS->"hud_gems";case PRESTIGE->"hud_prestige";default->widget.name().toLowerCase(Locale.ROOT);};}
    public static String svg(String id){return "<svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='1.65' stroke-linecap='round' stroke-linejoin='round' aria-hidden='true'>"+definition(id).get("path").getAsString()+"</svg>";}
    public static void draw(GuiGraphicsExtractor graphics,String id,int x,int y,int size){
        String key=DEFINITIONS.has(id)?id:"extensions";
        var image=Identifier.fromNamespaceAndPath("kiru","textures/ui/modules/"+key.toLowerCase(Locale.ROOT)+".png");
        graphics.blit(RenderPipelines.GUI_TEXTURED,image,x,y,0,0,size,size,64,64,64,64);
    }
    private ModuleIdentity(){}
}
