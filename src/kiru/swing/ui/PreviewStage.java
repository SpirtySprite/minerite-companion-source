package kiru.swing.ui;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;


public final class PreviewStage {
    private static final Identifier ELLIPSE=Identifier.parse("kiru:textures/ui/studio_ellipse.png");
    public static void draw(GuiGraphicsExtractor g,int x,int y,int width,int height){
        if(width<8||height<8)return;
        g.enableScissor(x,y,x+width,y+height);
        try{
            UiTheme.rounded(g,x,y,width,height,ClientSkin.PANEL);
            g.fillGradient(x+1,y+1,x+width-1,y+height-1,UiOptions.current.tint(ClientSkin.RAISED),UiOptions.current.tint(ClientSkin.CANVAS));
            int cx=x+width/2,cy=y+(int)(height*.86),rx=Math.max(14,(int)(width*.34)),ry=Math.max(5,Math.min(18,height/12));
            ellipse(g,cx,cy+3,rx+3,ry+1,0x22000000);
            ellipse(g,cx,cy,rx,ry,ClientSkin.CANVAS);ellipse(g,cx,cy-2,rx,ry,ClientSkin.RAISED);

            g.fill(x+width/5,y+height-12,x+width*4/5,y+height-11,UiTheme.alpha(UiTheme.LINE,.5f));
        }finally{g.disableScissor();}
    }
    private static void ellipse(GuiGraphicsExtractor g,int cx,int cy,int rx,int ry,int color){g.blit(RenderPipelines.GUI_TEXTURED,ELLIPSE,cx-rx,cy-ry,0,0,rx*2,ry*2,512,128,512,128,UiOptions.current.tint(color));}
}
