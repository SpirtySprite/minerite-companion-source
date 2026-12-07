package kiru.swing.front;

import kiru.swing.hud.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.network.chat.Component;

public final class FrontTheme {
    public static final int RED=0xFFE07A70;
    public static int TEXT=kiru.swing.ui.ClientSkin.TEXT, MUTED=kiru.swing.ui.ClientSkin.MUTED, LINE=kiru.swing.ui.ClientSkin.LINE;
    public static final Identifier LOGO=Identifier.parse("kiru:textures/ui/client.png");

    public static Component type(String text,boolean heading){
        var component=Component.literal(text);
        if(kiru.swing.ui.UiOptions.current.smoothText&&text.codePoints().noneMatch(c->Character.getType(c)==Character.PRIVATE_USE||c>=0xA000&&c<=0xAFFF))
            component.setStyle(net.minecraft.network.chat.Style.EMPTY.withFont(new net.minecraft.network.chat.FontDescription.Resource(Identifier.parse(heading?"kiru:heading":"kiru:ui"))));
        return component;
    }
    public static int width(String text,boolean heading){return Minecraft.getInstance().font.width(type(text,heading));}
    public static void text(GuiGraphicsExtractor g,String text,int x,int y,float scale,int color,boolean heading){
        g.pose().pushMatrix();try{g.pose().translate(x,y);g.pose().scale(scale,scale);g.text(Minecraft.getInstance().font,type(text,heading),0,0,color,false);}finally{g.pose().popMatrix();}
    }
    public static void fit(GuiGraphicsExtractor g,String text,int x,int y,int width,float max,int color,boolean heading){text(g,text,x,y,Math.min(max,width/(float)Math.max(1,width(text,heading))),color,heading);}
    public static void background(GuiGraphicsExtractor g,boolean pause){
        int w=g.guiWidth(),h=g.guiHeight();
        var options=kiru.swing.ui.UiOptions.current;
        if(!pause)Minecraft.getInstance().gameRenderer.panorama().extractRenderState(g,w,h);
        g.fill(0,0,w,h,UiTheme.alpha(kiru.swing.ui.ClientSkin.CANVAS,(float)options.dim*(pause?.88f:.55f)));
    }
    public static void surface(GuiGraphicsExtractor g,int x,int y,int w,int h,int fill){UiTheme.rounded(g,x,y,w,h,UiTheme.alpha(fill,(float)kiru.swing.ui.UiOptions.current.opacity));}
    public static void logo(GuiGraphicsExtractor g,int x,int y,int size){g.blit(RenderPipelines.GUI_TEXTURED,LOGO,x,y,0,0,size,size,64,64,64,64);}
    public static String version(){return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(kiru.swing.update.UpdateRules.MOD_ID).map(m->m.getMetadata().getVersion().getFriendlyString()).orElse("");}
    public static void masthead(GuiGraphicsExtractor g,int x,int y,int width,String section){
        logo(g,x,y,24);
        int room=width-Math.round(FrontTheme.width(section,false)*.65f)-44;
        fit(g,kiru.swing.ui.ClientBrand.name(),x+32,y+5,Math.max(1,room),1.2f,TEXT,true);
        int tw=(int)(FrontTheme.width(section,false)*.65);text(g,section,x+width-tw,y+8,.65f,MUTED,false);
    }
}
