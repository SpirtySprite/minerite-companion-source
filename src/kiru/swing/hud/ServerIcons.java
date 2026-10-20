package kiru.swing.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

 
public final class ServerIcons {
    private static final java.util.Map<String,Identifier> ICONS=new java.util.HashMap<>();
    public static void draw(GuiGraphicsExtractor g,String icon,int x,int y,int size){
        var id=ICONS.computeIfAbsent(icon,key->Identifier.parse("kiru:textures/server/"+key+".png"));
        g.blit(RenderPipelines.GUI_TEXTURED,id,x,y,0,0,size,size,16,16,16,16);
    }
    private ServerIcons(){}
}
