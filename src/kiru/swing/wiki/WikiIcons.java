package kiru.swing.wiki;

import com.google.gson.Gson;
import java.nio.charset.StandardCharsets;
import java.util.*;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

 
public final class WikiIcons {
    public record Icon(String kind,String model,String material,int number){}
    public record Badge(String source,int width,int height,int[] bounds,String sha256){}
    public record Manifest(Map<String,Icon> entries,Map<String,Badge> badges){}
    private static Manifest manifest;
    private static final Map<String,ItemStack> stacks=new HashMap<>();
    private static Object resources,level;
    private static Manifest manifest(){
        if(manifest==null)try(var stream=WikiIcons.class.getResourceAsStream("/assets/kiru/wiki-icons.json")){
            if(stream==null)throw new IllegalStateException("Missing wiki icons");
            manifest=new Gson().fromJson(new java.io.InputStreamReader(stream,StandardCharsets.UTF_8),Manifest.class);
        }catch(Exception failure){throw new IllegalStateException("Cannot load wiki icons",failure);}
        return manifest;
    }
    public static void draw(GuiGraphicsExtractor g,WikiCatalog.Entry entry,int x,int y,int size){
        var icon=manifest().entries.get(entry.id());
        if(icon==null)return;
        if(icon.kind.equals("prestige")){prestige(g,icon.number,x,y,size);return;}
        var mc=Minecraft.getInstance();
        
        if(mc.level==null){UiTheme.icon(g,entry.category().equals("pioches")?"pickaxe":entry.category().equals("minerais")?"ore":"coin",x,y,size,UiTheme.MUTED);return;}
        if(resources!=mc.getResourceManager()||level!=mc.level){resources=mc.getResourceManager();level=mc.level;stacks.clear();}
        ItemStack stack=stacks.computeIfAbsent(entry.id(),id->{
            var item=new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(icon.material)));
            if(icon.model!=null&&!icon.model.isBlank())item.set(DataComponents.ITEM_MODEL,Identifier.parse(icon.model));
            return item;
        });
        g.pose().pushMatrix();
        try{g.pose().translate(x,y);g.pose().scale(size/16f,size/16f);g.item(stack,0,0);}
        finally{g.pose().popMatrix();}
    }
    private static void prestige(GuiGraphicsExtractor g,int number,int x,int y,int size){
        var data=manifest();var frame=data.badges.get("rebirth_badge_mythique");
        float scale=size/(float)frame.width;
        g.pose().pushMatrix();
        try{
            g.pose().translate(x,y+(size-frame.height*scale)/2);g.pose().scale(scale,scale);
            g.blit(RenderPipelines.GUI_TEXTURED,texture("rebirth_badge_mythique"),0,0,0,0,frame.width,frame.height,frame.width,frame.height,frame.width,frame.height);
            String digits=Integer.toString(number);int total=digits.length()-1;
            for(char digit:digits.toCharArray()){int[] bounds=data.badges.get("rebirth_"+digit).bounds;total+=bounds[2]-bounds[0];}
            int left=(frame.width-total)/2;
            for(char digit:digits.toCharArray()){
                var badge=data.badges.get("rebirth_"+digit);int[] b=badge.bounds;int w=b[2]-b[0],h=b[3]-b[1];
                g.blit(RenderPipelines.GUI_TEXTURED,texture("rebirth_"+digit),left,b[1],b[0],b[1],w,h,w,h,badge.width,badge.height);left+=w+1;
            }
        }finally{g.pose().popMatrix();}
    }
    private static Identifier texture(String name){return Identifier.parse("kiru:textures/wiki/"+name+".png");}
    private WikiIcons(){}
}
