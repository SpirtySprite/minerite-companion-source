package kiru.swing.ui;

import kiru.swing.hud.UiTheme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

public final class RpgSurfaces {
    public static final int GOLD=0xFFFFB072, INK=ClientSkin.TEXT, MUTED=ClientSkin.MUTED;
    public static final int ENDER=0xFFB59AE0, STEEL=0xFF79C7F5;
    private static final FontDescription.Resource FONT=new FontDescription.Resource(Identifier.parse("kiru:ui"));
    private static final FontDescription.Resource DOSSIER_FONT=new FontDescription.Resource(Identifier.parse("kiru:dossier"));
    private static final Identifier DEFAULT_FONT=Identifier.parse("minecraft:default");

    public static int accent(ItemStack stack){
        int rarity=kiru.swing.modules.RarityOutlines.color(stack);
        return rarity==0?UiTheme.ACCENT:0xFF000000|rarity;
    }
    public static FormattedCharSequence typography(Component component){
        return typography(component.getVisualOrderText());
    }
    public static FormattedCharSequence typography(FormattedCharSequence source){
        if(!UiOptions.current.smoothText)return source;
        return typography(source,FONT);
    }
    public static FormattedCharSequence dossier(FormattedCharSequence source){return typography(source,DOSSIER_FONT);}
    public static Component caption(String text){return Component.literal(text).withStyle(net.minecraft.network.chat.Style.EMPTY.withFont(DOSSIER_FONT));}
    private static FormattedCharSequence typography(FormattedCharSequence source,FontDescription.Resource font){
        return sink->source.accept((index,style,code)->sink.accept(index,
            Character.getType(code)==Character.PRIVATE_USE||code>=0xA000&&code<=0xAFFF?style:
            style.getFont() instanceof FontDescription.Resource resource&&(resource.id().equals(DEFAULT_FONT)||resource.id().equals(FONT.id()))?style.withFont(font):style,code));
    }
    public static Component typographyComponent(Component source){
        if(!UiOptions.current.smoothText)return source;
        return styledComponent(source,FONT);
    }
    public static Component clientComponent(Component source){return styledComponent(source,FONT);}
    public static Component dossierComponent(Component source){return styledComponent(source,DOSSIER_FONT);}
    private static Component styledComponent(Component source,FontDescription.Resource font){
        var result=Component.empty();
        source.visit((style,text)->{
            if(!(style.getFont() instanceof FontDescription.Resource resource)||!resource.id().equals(DEFAULT_FONT)){
                result.append(Component.literal(text).withStyle(style));return java.util.Optional.empty();
            }
            int begin=0;
            while(begin<text.length()){
                int code=text.codePointAt(begin),end=begin+Character.charCount(code);
                boolean glyph=serverGlyph(code);
                while(end<text.length()&&serverGlyph(text.codePointAt(end))==glyph)end+=Character.charCount(text.codePointAt(end));
                result.append(Component.literal(text.substring(begin,end)).withStyle(glyph?style:style.withFont(font)));
                begin=end;
            }
            return java.util.Optional.empty();
        },net.minecraft.network.chat.Style.EMPTY);
        return result;
    }
    public static void label(GuiGraphicsExtractor g,String text,int x,int y,int width,float scale,int color,boolean heading){
        if(width<=0)return;
        var font=net.minecraft.client.Minecraft.getInstance().font;
        var label=Component.literal(kiru.swing.i18n.FrenchUI.text(text));
        if(heading)label.withStyle(net.minecraft.ChatFormatting.BOLD);
        var component=dossierComponent(label);
        int limit=Math.max(1,(int)(width/scale));net.minecraft.network.chat.FormattedText shown=component;
        if(font.width(component)>limit)shown=net.minecraft.network.chat.FormattedText.composite(font.substrByWidth(component,Math.max(1,limit-font.width(caption("…")))),caption("…"));
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.text(font,net.minecraft.locale.Language.getInstance().getVisualOrder(shown),0,0,color,false);g.pose().popMatrix();
    }
    public static void clientLabel(GuiGraphicsExtractor g,Component text,int x,int y,int width,float scale,int color){
        if(width<=0)return;
        var font=net.minecraft.client.Minecraft.getInstance().font;
        var styled=clientComponent(text);
        int limit=Math.max(1,(int)(width/scale));
        net.minecraft.network.chat.FormattedText shown=styled;
        if(font.width(styled)>limit){
            var end=clientComponent(Component.literal("…"));
            shown=net.minecraft.network.chat.FormattedText.composite(font.substrByWidth(styled,Math.max(1,limit-font.width(end))),end);
        }
        g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale(scale,scale);
        g.text(font,net.minecraft.locale.Language.getInstance().getVisualOrder(shown),0,0,color,false);g.pose().popMatrix();
    }
    public static void menuTitle(GuiGraphicsExtractor g,net.minecraft.client.gui.Font font,String text,int x,int y,float scale,int color){
        label(g,text,x,y,Math.max(1,g.guiWidth()-x-4),scale,color,scale>=1.1f);
    }
    private static boolean serverGlyph(int code){return Character.getType(code)==Character.PRIVATE_USE||code>=0xA000&&code<=0xAFFF;}
    /** Native containers stay on Minecraft's slot grid. Only their surfaces move. */
    public static void window(GuiGraphicsExtractor g,int x,int y,int w,int h,int accent,float opacity){
        if(w<4||h<4||opacity<=0)return;
        var ui=UiOptions.current;
        float a=opacity*(float)ui.opacity;
        int line=UiTheme.mix(ui.line(),accent,.24f);
        UiTheme.roundedRaw(g,x-2,y+2,w+4,h+2,UiTheme.alpha(0xff000000,.32f*a),6);
        UiTheme.roundedRaw(g,x,y,w,h,UiTheme.alpha(line,a),4);
        UiTheme.roundedRaw(g,x+1,y+1,w-2,h-2,UiTheme.alpha(ui.tint(ClientSkin.CANVAS),a),3);
        g.fillGradient(x+2,y+2,x+w-2,y+Math.min(68,h-2),UiTheme.alpha(accent,.11f*a),UiTheme.alpha(accent,0));
    }
    public static void landscape(GuiGraphicsExtractor g,int x,int y,int w,int h,float opacity){
        if(w<1||h<1||UiOptions.current.highContrast)return;
        // Crop around the mountain pass, keeping the character silhouette out of the item area.
        int sw=Math.min(1250,Math.max(1,941*w/h)),sh=Math.min(941,Math.max(1,sw*h/w));
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,Identifier.parse("kiru:web/summit.png"),
            x,y,0,0,w,h,sw,sh,1672,941,UiTheme.alpha(0xffffffff,opacity));
        int shade=UiOptions.current.tint(ClientSkin.CANVAS);
        g.fillGradient(x,y,x+w,y+h,UiTheme.alpha(shade,.08f*opacity),UiTheme.alpha(shade,.95f*opacity));
    }
    public static void frame(GuiGraphicsExtractor g,int x,int y,int w,int h,int accent,float opacity){
        window(g,x,y,w,h,accent,opacity);
    }
    public static void screen(GuiGraphicsExtractor g,int x,int y,int w,int h,int accent){
        MenuTransitions.bounds(x,y,w,h);
        g.fill(0,0,g.guiWidth(),g.guiHeight(),UiTheme.alpha(0xff020712,(float)UiOptions.current.dim));
        window(g,x,y,w,h,accent,1);
    }
    public static void rule(GuiGraphicsExtractor g,int x,int y,int width,int accent){
        UiTheme.rule(g,x,y,width);
        if(width>0)g.fill(x,y,x+Math.min(width,26),y+1,accent);
    }
    public static void card(GuiGraphicsExtractor g,int x,int y,int w,int h,boolean hovered,boolean selected,int accent){
        var style=UiOptions.current.cardStyle;
        if(style!=SurfaceStyle.SOLID&&style!=SurfaceStyle.INHERIT){
            SurfacePainter.draw(g,x,y,w,h,style,accent,hovered?1:0,selected,1);
            return;
        }
        float opacity=(float)UiOptions.current.opacity;
        if(w<3||h<3)return;
        var ui=UiOptions.current;
        int base=ui.tint(ClientSkin.PANEL);
        int edge=selected?accent:hovered?UiTheme.mix(ui.line(),accent,.7f):ui.line();
        int fill=UiTheme.mix(base,accent,selected?.24f:hovered?.14f:.018f);
        int r=Math.min(4,Math.min(w,h)/3);
        UiTheme.roundedRaw(g,x,y,w,h,UiTheme.alpha(edge,opacity),r);
        UiTheme.roundedRaw(g,x+1,y+1,w-2,h-2,UiTheme.alpha(fill,opacity),Math.max(1,r-1));
        if(selected&&h>=18)g.fill(x+1,y+4,x+3,y+h-4,accent);
    }
    public static void medallion(GuiGraphicsExtractor g,int x,int y,int size,int accent){
        if(UiOptions.current.cardStyle==SurfaceStyle.TEXT)return;
        g.fillGradient(x,y,x+size,y+size,UiTheme.alpha(accent,.18f),UiTheme.alpha(accent,.03f));
        g.fill(x,y+size-1,x+size,y+size,accent);
    }
    public static void showcase(GuiGraphicsExtractor g,ItemStack stack,int x,int y,int width,int height,int accent){
        g.fillGradient(x,y,x+width,y+height,UiTheme.mix(UiOptions.current.tint(ClientSkin.RAISED),accent,.05f),UiOptions.current.tint(ClientSkin.CANVAS));
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,Identifier.parse("kiru:textures/ui/studio_ellipse.png"),x+8,y+height-17,0,0,width-16,12,512,128,512,128,0x50000000);
        float scale=Math.min((width-18)/16f,(height-22)/16f);
        g.pose().pushMatrix();g.pose().translate(x+(width-16*scale)/2,y+(height-16*scale)/2-3);g.pose().scale(scale,scale);g.item(stack,0,0);g.pose().popMatrix();
    }
    public static void slot(GuiGraphicsExtractor g,int x,int y,int size,ItemStack stack,boolean hovered,int accent){
        var ui=UiOptions.current;
        int rarity=stack.isEmpty()?0:kiru.swing.modules.RarityOutlines.color(stack);
        int key=rarity==0?accent:rarity;
        int well=ui.tint(stack.isEmpty()?ClientSkin.PANEL:ClientSkin.RAISED);
        int line=hovered?key:UiTheme.mix(well,ui.line(),.6f);
        UiTheme.roundedRaw(g,x,y,size,size,line,2);
        g.fillGradient(x+1,y+1,x+size-1,y+size-1,UiTheme.mix(well,key,hovered?.34f:.04f),ui.tint(ClientSkin.CANVAS));
        if(rarity!=0)g.fill(x+3,y+size-2,x+size-3,y+size-1,rarity);
    }
    private RpgSurfaces(){}
}
