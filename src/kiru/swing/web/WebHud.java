package kiru.swing.web;

import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import kiru.swing.hud.*;

public final class WebHud {
    private static final Identifier TEXTURE=Identifier.parse("minerite_companion:web_hud");
    private static final int WIDTH=640;
    private static final List<Panel> panels=new ArrayList<>();
    private static final List<Native> nativeDraws=new ArrayList<>();
    private static JsonArray anchors=new JsonArray();
    private static UltralightView view;
    private static DynamicTexture texture;
    private static boolean collecting,failed,restore=true;
    private static long nextCollect;
    private static String previous="";
    private static String cachedJson="";
    private static List<Panel> packed=List.of();
    private static int cachedHeight=256,warmup;
    private static boolean modelDirty=true,lastPreview;
    private record Fit(int width,int estimated,int actual){}
    private static final Map<HudLayout.Widget,Fit> fitted=new EnumMap<>(HudLayout.Widget.class);
    private static Object level;
    private static int guiWidth,guiHeight,atlasHeight=256;
    private record Panel(HudLayout.Widget widget,int width,int height,int x,int y,String html,int atlasX,int atlasY){}
    @FunctionalInterface private interface Painter {void draw(GuiGraphicsExtractor g);}
    private record Native(Painter painter){}
    public static boolean collecting(){return collecting;}
    public static String escape(String s){return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
    public static String text(String s){return escape(kiru.swing.i18n.FrenchUI.text(s));}
    public static String rich(Component component){
        var out=new StringBuilder();component.visit((style,value)->{String raw=kiru.swing.i18n.FrenchUI.text(value);var color=style.getColor();String css=color==null?"":" style='color:#"+String.format("%06x",color.getValue()&0xFFFFFF)+"'";out.append("<span").append(css).append(">");
            var part=new StringBuilder();for(int cp:raw.codePoints().toArray()){if(Character.getType(cp)==Character.PRIVATE_USE||cp>=0xA000&&cp<=0xBFFF||kiru.swing.modules.RarityOutlines.glyphNames().containsKey(new String(Character.toChars(cp)))){if(!part.isEmpty()){out.append(escape(part.toString()));part.setLength(0);}String glyph=new String(Character.toChars(cp));var literal=Component.literal(glyph).setStyle(style);int width=Minecraft.getInstance().font.width(literal);int index=nativeDraws.size();nativeDraws.add(new Native(g->g.text(Minecraft.getInstance().font,literal,0,0,0xFFFFFFFF,false)));out.append("<i data-native='").append(index).append("' style='width:").append(width).append("px;height:10px'></i>");}else part.appendCodePoint(cp);}out.append(escape(part.toString())).append("</span>");return Optional.empty();},net.minecraft.network.chat.Style.EMPTY);return out.toString();
    }
    public static String icon(ItemStack stack){return icon(stack,false);}
    public static String icon(ItemStack stack,boolean decorations){int index=nativeDraws.size();nativeDraws.add(new Native(g->{g.item(stack,0,0);if(decorations)g.itemDecorations(Minecraft.getInstance().font,stack,0,0);}));return "<i class='item' data-native='"+index+"'></i>";}
    public static String serverIcon(String name){int index=nativeDraws.size();nativeDraws.add(new Native(g->ServerIcons.draw(g,name,0,0,16)));return "<i class='item' data-native='"+index+"'></i>";}
    public static String header(String title,String right){return "<header><span class='eyebrow'>"+text(title)+"</span><span class='muted'>"+text(right)+"</span></header>";}
    public static String row(String icon,String title,String amount,double progress){return "<div class='row'>"+icon+"<div class='row-copy'><div class='row-label'>"+title+"</div>"+(progress>=0?"<div class='track'><b style='width:"+Math.clamp(progress*100,0,100)+"%'></b></div>":"")+"</div><strong class='count'>"+text(amount)+"</strong></div>";}
    public static void panel(HudLayout.Widget widget,PanelLayout.Bounds box,int width,int height,String html){var fit=fitted.get(widget);if(fit!=null&&(fit.width()!=width||fit.estimated()!=height)){fitted.remove(widget);fit=null;}int actual=fit!=null&&fit.width()==width&&fit.estimated()==height?fit.actual():height;panels.add(new Panel(widget,width,actual,box.x(),box.y(),html,0,0));}
    public static boolean draw(GuiGraphicsExtractor g,boolean preview,Runnable collect){
        var mc=Minecraft.getInstance();if(failed||!WebUi.enabled()||!kiru.swing.ui.UiOptions.current.webHud)return false;
        if(mc.player==null)return false;
        if(!preview&&(mc.gui.hud.isHidden()||mc.gui.screen()!=null))return true;
        try{
            if(lastPreview!=preview){lastPreview=preview;nextCollect=0;}
            if(level!=mc.level||guiWidth!=g.guiWidth()||guiHeight!=g.guiHeight()){nextCollect=0;level=mc.level;guiWidth=g.guiWidth();guiHeight=g.guiHeight();}
            if(System.nanoTime()>=nextCollect){panels.clear();nativeDraws.clear();collecting=true;try{collect.run();}finally{collecting=false;}nextCollect=System.nanoTime()+50_000_000L;modelDirty=true;}
            return paint(g);
        }catch(Exception|LinkageError failure){collecting=false;failed=true;System.getLogger("MineriteCompanion").log(System.Logger.Level.ERROR,"HUD renderer unavailable, using native HUD",failure);close();return false;}
    }
    private static boolean paint(GuiGraphicsExtractor g)throws Exception{
        if(panels.isEmpty())return true;
        if(modelDirty){
        int x=0,y=0,rowHeight=0;var model=new JsonArray();var nextPacked=new ArrayList<Panel>();
        for(var p:panels){if(p.width()>WIDTH)throw new IllegalStateException("HUD panel exceeds atlas width");if(x+p.width()>WIDTH){x=0;y+=rowHeight+4;rowHeight=0;}var s=HudLayout.panel(p.widget());String style=HudLayout.style(p.widget()).name();var item=WebUi.object("id",p.widget().name(),"x",x,"y",y,"w",p.width(),"h",p.height(),"html",p.html(),"style",style,"background",s.background,"opacity",s.opacity,"border",s.border,"rounded",s.rounded);model.add(item);nextPacked.add(new Panel(p.widget(),p.width(),p.height(),p.x(),p.y(),p.html(),x,y));x+=p.width()+4;rowHeight=Math.max(rowHeight,p.height());}
        int needed=y+rowHeight+4,targetHeight=256;while(targetHeight<needed)targetHeight*=2;if(targetHeight>2048)throw new IllegalStateException("HUD atlas capacity exceeded");
        var ui=kiru.swing.ui.UiOptions.current;cachedJson=WebUi.object("panels",model,"accent",String.format("#%06x",ui.accentColor()&0xFFFFFF),"ink",String.format("#%06x",ui.text()&0xFFFFFF),"muted",String.format("#%06x",ui.muted()&0xFFFFFF),"light",ui.light(),"radius",ui.radius).toString();packed=nextPacked;cachedHeight=targetHeight;modelDirty=false;}
        int targetHeight=cachedHeight;var mc=Minecraft.getInstance();double scale=Math.clamp(mc.getWindow().getWidth()/(double)Math.max(1,g.guiWidth()),1,3);int width=(int)Math.ceil(WIDTH*scale),height=(int)Math.ceil(targetHeight*scale);
        if(view==null){String html=resource("hud.html").replace("{{CSS}}",resource("hud.css")).replace("{{FONT}}",Base64.getEncoder().encodeToString(font()));view=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),width,height,scale,html);}
        if(texture==null||view.width()!=width||view.height()!=height||view.scale()!=scale){view.resize(width,height,scale);if(texture!=null)mc.getTextureManager().release(TEXTURE);texture=new DynamicTexture(()->"Companion HUD atlas",new NativeImage(width,height,true));mc.getTextureManager().register(TEXTURE,texture);restore=true;previous="";warmup=30;}atlasHeight=targetHeight;
        String json=cachedJson;boolean changed=!json.equals(previous);
        if(!json.equals(previous)&&view.evaluate("typeof updateHud").equals("function")){view.evaluate("updateHud("+json+")");previous=json;}
        var upload=changed||restore||warmup-->0?view.renderUpload(restore):null;if(upload!=null){com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,upload.x(),upload.y(),upload.width(),upload.height());restore=false;anchors=JsonParser.parseString(view.evaluate("JSON.stringify(Array.from(document.querySelectorAll('[data-native]')).map(function(n){var r=n.getBoundingClientRect();return {id:+n.dataset.native,x:r.left,y:r.top}}))")).getAsJsonArray();}
        if(upload!=null){var measured=JsonParser.parseString(view.evaluate("JSON.stringify(Array.from(document.querySelectorAll('section')).map(function(n){return {id:n.id,height:n.scrollHeight}}))")).getAsJsonArray();for(var value:measured){var v=value.getAsJsonObject();var widget=HudLayout.Widget.valueOf(v.get("id").getAsString());int actual=v.get("height").getAsInt();for(var p:packed)if(p.widget()==widget&&actual>p.height()){var old=fitted.get(widget);fitted.put(widget,new Fit(p.width(),old==null?p.height():old.estimated(),Math.min(1024,actual)));nextCollect=0;}}}
        var occupied=new ArrayList<PanelLayout.Bounds>();var drawing=new ArrayList<>(packed);drawing.sort(Comparator.<Panel>comparingInt(p->HudLayout.panel(p.widget()).positioned?0:1).thenComparingLong(p->-(long)p.width()*p.height()));
        for(var p:drawing){var box=HudLayout.place(p.widget(),g,p.width(),p.height(),p.x(),p.y());if(!HudLayout.panel(p.widget()).positioned)box=avoid(box,occupied,g.guiWidth(),g.guiHeight());occupied.add(box);HudLayout.bounds.put(p.widget(),box);g.enableScissor(box.x(),box.y(),box.x()+box.width(),box.y()+box.height());try{
            g.blit(texture.getTextureView(),texture.getSampler(),box.x(),box.y(),box.x()+Math.round(p.width()*box.scale()),box.y()+Math.round(p.height()*box.scale()),p.atlasX()/(float)WIDTH,(p.atlasX()+p.width())/(float)WIDTH,p.atlasY()/(float)atlasHeight,(p.atlasY()+p.height())/(float)atlasHeight);
            for(var a:anchors){var anchor=a.getAsJsonObject();float ax=anchor.get("x").getAsFloat(),ay=anchor.get("y").getAsFloat();int id=anchor.get("id").getAsInt();if(ax<p.atlasX()||ax>=p.atlasX()+p.width()||ay<p.atlasY()||ay>=p.atlasY()+p.height()||id>=nativeDraws.size())continue;g.pose().pushMatrix();try{g.pose().translate(box.x()+(ax-p.atlasX())*box.scale(),box.y()+(ay-p.atlasY())*box.scale());g.pose().scale(box.scale(),box.scale());nativeDraws.get(id).painter().draw(g);}finally{g.pose().popMatrix();}}
        }finally{g.disableScissor();}}
        return !previous.isEmpty();
    }
    private static PanelLayout.Bounds avoid(PanelLayout.Bounds target,List<PanelLayout.Bounds> occupied,int width,int height){
        if(occupied.stream().noneMatch(b->overlaps(target,b)))return target;
        var xs=new LinkedHashSet<Integer>();var ys=new LinkedHashSet<Integer>();xs.add(target.x());ys.add(target.y());xs.add(4);ys.add(4);xs.add(width-target.width()-4);ys.add(height-target.height()-4);
        for(var b:occupied){xs.add(b.x()-target.width()-6);xs.add(b.x()+b.width()+6);ys.add(b.y()-target.height()-6);ys.add(b.y()+b.height()+6);}
        PanelLayout.Bounds best=target;int score=Integer.MAX_VALUE;
        for(int x:xs)for(int y:ys){if(x<4||y<4||x+target.width()>width-4||y+target.height()>height-4)continue;int distance=Math.abs(x-target.x())+Math.abs(y-target.y());if(distance>=score)continue;var candidate=new PanelLayout.Bounds(x,y,target.width(),target.height(),target.scale());boolean free=true;for(var b:occupied)if(overlaps(candidate,b)){free=false;break;}if(free){best=candidate;score=distance;}}
        return best;
    }
    private static boolean overlaps(PanelLayout.Bounds a,PanelLayout.Bounds b){return a.x()<b.x()+b.width()+3&&a.x()+a.width()+3>b.x()&&a.y()<b.y()+b.height()+3&&a.y()+a.height()+3>b.y();}
    private static byte[] font()throws Exception{try(var in=WebHud.class.getResourceAsStream("/assets/kiru/font/ui.ttf")){return Objects.requireNonNull(in).readAllBytes();}}
    private static String resource(String name)throws Exception{try(var in=WebHud.class.getResourceAsStream("/assets/kiru/web/"+name)){return new String(Objects.requireNonNull(in).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}}
    public static void close(){if(texture!=null){Minecraft.getInstance().getTextureManager().release(TEXTURE);texture=null;}if(view!=null){view.close();view=null;}panels.clear();nativeDraws.clear();packed=List.of();fitted.clear();modelDirty=true;cachedJson="";previous="";nextCollect=0;restore=true;}
    private WebHud(){}
}
