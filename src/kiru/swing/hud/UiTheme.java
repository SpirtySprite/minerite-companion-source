package kiru.swing.hud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import kiru.swing.ui.ClientSkin;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class UiTheme {
    public static int TEXT = ClientSkin.TEXT;
    public static int MUTED = ClientSkin.MUTED;
    public static int ACCENT = ClientSkin.ACCENT;
    public static int GOLD = 0xFFF0D096;
    public static final int GREEN = 0xFF6EE1BA;
    public static int LINE = ClientSkin.LINE;
    private static final Identifier ROUND = Identifier.parse("kiru:textures/ui/rounded.png");
    private static final java.util.Map<String, Identifier> ICONS = new java.util.HashMap<>();

    public static void rounded(GuiGraphicsExtractor g,int x,int y,int w,int h,int color){if(!HudLayout.textOnly())roundedRaw(g,x,y,w,h,kiru.swing.ui.UiOptions.current.tint(color));}
    public static void roundedRaw(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        roundedRaw(g,x,y,w,h,color,kiru.swing.ui.UiOptions.current.radius);
    }
    public static void roundedRaw(GuiGraphicsExtractor g,int x,int y,int w,int h,int color,int radius){
        if (w <= 0 || h <= 0 || color >>> 24 == 0) { return; }
        int r = Math.min(radius, Math.min(w / 2, h / 2));
        if (r < 2) { g.fill(x, y, x + w, y + h, color); return; }
        g.fill(x + r, y, x + w - r, y + h, color);
        g.fill(x, y + r, x + r, y + h - r, color);
        g.fill(x + w - r, y + r, x + w, y + h - r, color);
        corner(g, x, y, r, 0, 0, color); corner(g, x + w - r, y, r, 192, 0, color);
        corner(g, x, y + h - r, r, 0, 192, color); corner(g, x + w - r, y + h - r, r, 192, 192, color);
    }
    private static void corner(GuiGraphicsExtractor g, int x, int y, int r, int u, int v, int color) {
        g.blit(RenderPipelines.GUI_TEXTURED, ROUND, x, y, u, v, r, r, 64, 64, 256, 256, color);
    }
    public static void icon(GuiGraphicsExtractor g, String name, int x, int y, int size, int color) {
        var id = ICONS.computeIfAbsent(name, key -> Identifier.parse("kiru:textures/ui/" + key + ".png"));
        g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0, 0, size, size, 96, 96, 96, 96, color);
    }
    public static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h){panel(g,x,y,w,h,(float)kiru.swing.ui.UiOptions.current.opacity);}
    public static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h,float opacity){panel(g,x,y,w,h,opacity,true,true);}
    public static void panel(GuiGraphicsExtractor g,int x,int y,int w,int h,float opacity,boolean border,boolean round){
        if(opacity<=0)return;
        if(border){panelShape(g,x-1,y+2,w+2,h+1,alpha(0x26000000,opacity),round);panelShape(g,x,y,w,h,alpha(LINE,opacity),round);}
        int inset=border?1:0;panelShape(g,x+inset,y+inset,w-inset*2,h-inset*2,alpha(ClientSkin.PANEL,opacity),round);
    }
    private static void panelShape(GuiGraphicsExtractor g,int x,int y,int w,int h,int color,boolean round){if(round)rounded(g,x,y,w,h,color);else g.fill(x,y,x+w,y+h,kiru.swing.ui.UiOptions.current.tint(color));}
    public static void screen(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        kiru.swing.ui.MenuTransitions.bounds(x,y,w,h);
        g.fillGradient(0,0,g.guiWidth(),g.guiHeight(),alpha(0xFF000000,(float)kiru.swing.ui.UiOptions.current.dim*.83f),alpha(0xFF000000,(float)kiru.swing.ui.UiOptions.current.dim));
        shadow(g,x,y,w,h,(float)kiru.swing.ui.UiOptions.current.opacity);
        rounded(g, x, y, w, h, alpha(LINE,(float)kiru.swing.ui.UiOptions.current.opacity));
        rounded(g, x + 1, y + 1, w - 2, h - 2, alpha(ClientSkin.CANVAS,(float)kiru.swing.ui.UiOptions.current.opacity));

    }
    public static void shadow(GuiGraphicsExtractor g,int x,int y,int w,int h,float opacity){
        if(!kiru.swing.ui.UiOptions.current.softSurfaces)return;
        rounded(g,x-2,y+2,w+4,h+2,alpha(0x33000000,opacity));
    }
    public static void surface(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean selected) {
        card(g,x,y,w,h,0,selected,ACCENT);
    }
    public static void card(GuiGraphicsExtractor g,int x,int y,int w,int h,float hover,boolean selected,int accent){kiru.swing.ui.SurfacePainter.draw(g,x,y,w,h,kiru.swing.ui.UiOptions.current.cardStyle,accent,hover,selected,(float)kiru.swing.ui.UiOptions.current.opacity);}
    public static void button(GuiGraphicsExtractor g, int x, int y, int w, int h, float hover, boolean active) {
        roundedRaw(g,x,y,w,h,active?mix(LINE,ACCENT,hover*.8f):alpha(LINE,.68f));
        rounded(g,x+1,y+1,w-2,h-2,mix(active?ClientSkin.RAISED:ClientSkin.PANEL,ClientSkin.LINE,hover*.62f));
    }

    public static void label(GuiGraphicsExtractor g,String text,int x,int y,int width,float scale,int color,boolean heading){
        if(width<=0)return;
        if(kiru.swing.ui.UiOptions.current.smoothText)scale=Math.max(.8f,scale);
        text=kiru.swing.i18n.FrenchUI.text(text);
        float minimum=scale*.85f;
        if(kiru.swing.front.FrontTheme.width(text,heading)*minimum>width){
            int end=text.length();
            while(end>0&&kiru.swing.front.FrontTheme.width(text.substring(0,end)+"…",heading)*minimum>width)
                end=text.offsetByCodePoints(end,-1);
            text=text.substring(0,end)+"…";
        }
        kiru.swing.front.FrontTheme.fit(g,text,x,y,width,scale,color,heading);
    }
    public static void menuTitle(GuiGraphicsExtractor g,net.minecraft.client.gui.Font font,String text,int x,int y,float size,int color){
        text=kiru.swing.i18n.FrenchUI.text(text);

        label(g,text,x,y,Math.max(1,(int)Math.ceil(font.width(text)*size)),size,color,size>=1.1f);
    }
    public static void title(GuiGraphicsExtractor g, net.minecraft.client.gui.Font font, String text, int x, int y, float size, int color) {
        text=kiru.swing.i18n.FrenchUI.text(text);
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale(size, size);
        kiru.swing.i18n.FrenchUI.draw(g,font, text, 0, 0, color, false); g.pose().popMatrix();
    }
    public static void rule(GuiGraphicsExtractor g, int x, int y, int w) { if(!HudLayout.textOnly())g.fill(x, y, x + w, y + 1, LINE); }
    public static int alpha(int color, float opacity) { return ((int) ((color >>> 24) * Math.clamp(opacity, 0, 1)) << 24) | (color & 0xFFFFFF); }
    /** Select foreground ink for a user-selected swatch against either light or dark backgrounds. */
    public static int contrastingInk(int fill){
        int red=fill>>16&255,green=fill>>8&255,blue=fill&255;
        return red*299+green*587+blue*114>=145000?ClientSkin.ON_ACCENT:0xffffffff;
    }
    public static int mix(int from, int to, float amount) {
        float t = Math.clamp(amount, 0, 1); int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) { out |= Math.round(((from >>> shift) & 255) * (1 - t) + ((to >>> shift) & 255) * t) << shift; }
        return out;
    }
}
