package kiru.swing.ui;

import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class SurfacePainter {
    public static void draw(GuiGraphicsExtractor g,int x,int y,int w,int h,SurfaceStyle style,int accent,float hover,boolean selected,float opacity){
        draw(g,x,y,w,h,style,accent,hover,selected,opacity,UiOptions.current);
    }
    public static void draw(GuiGraphicsExtractor g,int x,int y,int w,int h,SurfaceStyle style,int accent,float hover,boolean selected,float opacity,UiOptions palette){
        draw(g,x,y,w,h,style,accent,hover,selected,opacity,palette,true,true);
    }
    public static void draw(GuiGraphicsExtractor g,int x,int y,int w,int h,SurfaceStyle style,int accent,
                            float hover,boolean selected,float opacity,UiOptions palette,boolean border,boolean rounded){
        if(w<=0||h<=0||opacity<=0)return;
        if(style==null||style==SurfaceStyle.INHERIT)style=SurfaceStyle.SOLID;
        int line=UiTheme.alpha(palette.line(),opacity),ink=UiTheme.alpha(accent,opacity);
        int base=palette.tint(UiTheme.mix(ClientSkin.PANEL,ClientSkin.RAISED,Math.max(hover,selected?.7f:0)));
        switch(style){
            case SOLID->{
                int inset=border?1:0;
                if(border)fill(g,x,y,w,h,selected?ink:UiTheme.mix(line,ink,hover*.44f),rounded);
                fill(g,x+inset,y+inset,w-2*inset,h-2*inset,UiTheme.alpha(base,opacity),rounded);
                if(border&&w>8&&h>4&&selected)g.fill(x+3,y+h-2,x+w-3,y+h,ink);
            }
            case GLASS->{
                fill(g,x,y,w,h,UiTheme.alpha(base,opacity*.3f),rounded);
                if(border&&w>16)g.fill(x+8,y,x+w-8,y+1,UiTheme.alpha(palette.text(),opacity*.12f));
            }
            case OUTLINE->{
                if(border)outline(g,x,y,w,h,selected?ink:line,rounded?palette.radius:0);
                if(hover>.01f)fill(g,x+1,y+1,w-2,h-2,UiTheme.alpha(base,opacity*hover*.18f),rounded);
            }
            case TEXT->{if(selected)g.fill(x,y+8,x+2,y+h-8,ink);}
            case LINE->{if(border)g.fill(x,y+h-1,x+w,y+h,selected?ink:line);}
            case ACCENT->{
                fill(g,x,y,w,h,UiTheme.alpha(base,opacity*.75f),rounded);
                if(border&&h>14)g.fill(x,y+7,x+2,y+h-7,ink);
            }
            case GRADIENT->{
                fill(g,x,y,w,h,UiTheme.alpha(base,opacity),rounded);
                if(w>10&&h>2)g.fillGradient(x+5,y+1,x+w-5,y+h-1,UiTheme.alpha(accent,opacity*.13f),UiTheme.alpha(base,0));
            }
            default->{}
        }
    }
    private static void fill(GuiGraphicsExtractor g,int x,int y,int w,int h,int color,boolean rounded){
        if(w<=0||h<=0)return;
        if(rounded)UiTheme.roundedRaw(g,x,y,w,h,color);
        else g.fill(x,y,x+w,y+h,color);
    }
    private static void outline(GuiGraphicsExtractor g,int x,int y,int w,int h,int color,int requestedRadius){
        int radius=Math.min(requestedRadius,Math.min(w,h)/2);
        if(radius<2){g.outline(x,y,w,h,color);return;}
        int previous=radius;
        for(int row=0;row<radius;row++){
            double dy=radius-row-.5;
            int edge=radius-(int)Math.round(Math.sqrt(radius*radius-dy*dy));
            int end=row==0?w-edge:Math.max(edge+1,previous);
            g.fill(x+edge,y+row,x+end,y+row+1,color);
            g.fill(x+edge,y+h-row-1,x+end,y+h-row,color);
            if(row!=0){
                g.fill(x+w-end,y+row,x+w-edge,y+row+1,color);
                g.fill(x+w-end,y+h-row-1,x+w-edge,y+h-row,color);
            }
            previous=edge;
        }
        if(h>2*radius){
            g.fill(x,y+radius,x+1,y+h-radius,color);
            g.fill(x+w-1,y+radius,x+w,y+h-radius,color);
        }
    }
    private SurfacePainter(){}
}
