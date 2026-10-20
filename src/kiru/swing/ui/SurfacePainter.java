package kiru.swing.ui;

import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class SurfacePainter {
    public static void draw(GuiGraphicsExtractor g,int x,int y,int w,int h,SurfaceStyle style,int accent,float hover,boolean selected,float opacity){
        draw(g,x,y,w,h,style,accent,hover,selected,opacity,UiOptions.current);
    }
    public static void draw(GuiGraphicsExtractor g,int x,int y,int w,int h,SurfaceStyle style,int accent,float hover,boolean selected,float opacity,UiOptions palette){
        if(w<=0||h<=0||opacity<=0)return;
        if(style==null||style==SurfaceStyle.INHERIT)style=SurfaceStyle.SOLID;
        int line=UiTheme.alpha(palette.line(),opacity),ink=UiTheme.alpha(accent,opacity);
        int base=palette.tint(UiTheme.mix(0xFF1B1D23,0xFF2B2E36,Math.max(hover,selected?.7f:0)));
        switch(style){
            case SOLID->UiTheme.roundedRaw(g,x,y,w,h,UiTheme.alpha(base,opacity));
            case GLASS->{UiTheme.roundedRaw(g,x,y,w,h,UiTheme.alpha(base,opacity*.3f));g.fill(x+8,y,x+w-8,y+1,UiTheme.alpha(0xFFD6DAE2,opacity*.12f));}
            case OUTLINE->{g.outline(x,y,w,h,selected?ink:line);if(hover>.01f)UiTheme.roundedRaw(g,x+1,y+1,w-2,h-2,UiTheme.alpha(base,opacity*hover*.18f));}
            case TEXT->{if(selected)g.fill(x,y+8,x+2,y+h-8,ink);}
            case LINE->g.fill(x,y+h-1,x+w,y+h,selected?ink:line);
            case ACCENT->{UiTheme.roundedRaw(g,x,y,w,h,UiTheme.alpha(base,opacity*.75f));g.fill(x,y+7,x+2,y+h-7,ink);}
            case GRADIENT->{UiTheme.roundedRaw(g,x,y,w,h,UiTheme.alpha(base,opacity));g.fillGradient(x+5,y+1,x+w-5,y+h-1,UiTheme.alpha(accent,opacity*.13f),UiTheme.alpha(base,0));}
            default->{}
        }
    }
    private SurfacePainter(){}
}
