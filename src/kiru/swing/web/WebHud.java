package kiru.swing.web;

import kiru.swing.ui.ClientBrand;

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
    private record Layout(int width, int height,float minimumScale,List<HudPacking.Request> requests, List<PanelLayout.Bounds> boxes) {}
    private static Layout layout;
    private static long packingCalculations;
    private static final Map<HudLayout.Widget,Fit> fitted=new EnumMap<>(HudLayout.Widget.class);
    private static Object level;
    private static int guiWidth,guiHeight,atlasHeight=256;
    private record Panel(HudLayout.Widget widget,int width,int height,int x,int y,String html,int atlasX,int atlasY){}
    @FunctionalInterface private interface Painter {void draw(GuiGraphicsExtractor g);}
    private record Native(Painter painter){}
    public static boolean collecting(){return collecting;}
    public static void invalidate(){nextCollect=0;}
    public static String escape(String s){return s==null?"":s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;");}
    public static String text(String s){return escape(kiru.swing.i18n.FrenchUI.text(s));}
    public static String rich(Component component){
        var out=new StringBuilder();component.visit((style,value)->{String raw=kiru.swing.i18n.FrenchUI.text(value);var color=style.getColor();String css=color==null?"":" style='color:#"+String.format("%06x",color.getValue()&0xFFFFFF)+"'";out.append("<span").append(css).append(">");
            var part=new StringBuilder();for(int cp:raw.codePoints().toArray()){if(Character.getType(cp)==Character.PRIVATE_USE||cp>=0xA000&&cp<=0xBFFF||kiru.swing.modules.RarityOutlines.glyphNames().containsKey(new String(Character.toChars(cp)))){if(!part.isEmpty()){out.append(escape(part.toString()));part.setLength(0);}String glyph=new String(Character.toChars(cp));var literal=Component.literal(glyph).setStyle(style);int width=Minecraft.getInstance().font.width(literal);int index=nativeDraws.size();nativeDraws.add(new Native(g->g.text(Minecraft.getInstance().font,literal,0,0,0xFFFFFFFF,false)));out.append("<i data-native='").append(index).append("' style='width:").append(width).append("px;height:10px'></i>");}else part.appendCodePoint(cp);}out.append(escape(part.toString())).append("</span>");return Optional.empty();},net.minecraft.network.chat.Style.EMPTY);return out.toString();
    }
    public static String icon(ItemStack stack){return icon(stack,false);}
    public static String icon(ItemStack stack,boolean decorations){int index=nativeDraws.size();nativeDraws.add(new Native(g->{g.item(stack,0,0);if(decorations)g.itemDecorations(Minecraft.getInstance().font,stack,0,0);}));return "<i class='item' data-native='"+index+"'></i>";}
    public static String sprite(String name){int index=nativeDraws.size();nativeDraws.add(new Native(g->g.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,Identifier.withDefaultNamespace("hud/"+name),0,0,9,9)));return "<i class='status-icon' data-native='"+index+"'></i>";}
    public static String serverIcon(String name){int index=nativeDraws.size();nativeDraws.add(new Native(g->ServerIcons.draw(g,name,0,0,16)));return "<i class='item' data-native='"+index+"'></i>";}
    public static String header(String title,String right){
        String lower=title.toLowerCase(java.util.Locale.ROOT);
        String id=lower.contains("inventaire")?"inventory":lower.contains("fabrication")?"crafting":lower.contains("pioche")||lower.contains("objectif")?"objectives":lower.contains("minerai")?"alerts":lower.contains("joueur")?"playerstatus":"session";
        return "<header><span class='hud-heading'>"+kiru.swing.ui.ModuleIdentity.svg(id)+"<span class='eyebrow'>"+text(title)+"</span></span><span class='muted'>"+text(right)+"</span></header>";
    }
    public static String row(String icon,String title,String amount,double progress){return "<div class='row'>"+icon+"<div class='row-copy'><div class='row-label'>"+title+"</div>"+(progress>=0?"<div class='track'><b style='width:"+Math.clamp(progress*100,0,100)+"%'></b></div>":"")+"</div><strong class='count'>"+text(amount)+"</strong></div>";}
    public static void panel(HudLayout.Widget widget,PanelLayout.Bounds box,int width,int height,String html){var fit=fitted.get(widget);if(fit!=null&&(fit.width()!=width||fit.estimated()!=height)){fitted.remove(widget);fit=null;}int actual=fit!=null&&fit.width()==width&&fit.estimated()==height?fit.actual():height;panels.add(new Panel(widget,width,actual,box.x(),box.y(),html,0,0));}
    public static boolean draw(GuiGraphicsExtractor g,boolean preview,Runnable collect){
        var mc=Minecraft.getInstance();
        if(failed||!WebUi.enabled()||!kiru.swing.ui.UiOptions.current.webHud||mc.player==null){invalidate();return false;}
        if(!preview&&(mc.gui.hud.isHidden()||mc.gui.screen()!=null)){invalidate();return true;}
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
        for(var p:panels){if(p.width()>WIDTH)throw new IllegalStateException("HUD panel exceeds atlas width");if(x+p.width()>WIDTH){x=0;y+=rowHeight+4;rowHeight=0;}var s=HudLayout.panel(p.widget());String style=HudLayout.style(p.widget()).name();var item=WebUi.object("id",p.widget().name(),"x",x,"y",y,"w",p.width(),"h",p.height(),"html",p.html(),"accent",kiru.swing.ui.ModuleIdentity.hex(kiru.swing.ui.ModuleIdentity.widgetId(p.widget())),"style",style,"background",s.background,"opacity",s.opacity*(p.widget()==HudLayout.Widget.STATUS?PlayerStatusHud.settings().opacity:1),"border",s.border,"rounded",s.rounded);model.add(item);nextPacked.add(new Panel(p.widget(),p.width(),p.height(),p.x(),p.y(),p.html(),x,y));x+=p.width()+4;rowHeight=Math.max(rowHeight,p.height());}
        int needed=y+rowHeight+4,targetHeight=256;while(targetHeight<needed)targetHeight*=2;if(targetHeight>2048)throw new IllegalStateException("HUD atlas capacity exceeded");
        var chrome=WebUi.chrome();chrome.add("panels",model);chrome.addProperty("motion",kiru.swing.ui.UiOptions.current.animations);cachedJson=chrome.toString();packed=nextPacked;cachedHeight=targetHeight;modelDirty=false;}
        int targetHeight=cachedHeight;var mc=Minecraft.getInstance();double scale=Math.clamp(mc.getWindow().getWidth()/(double)Math.max(1,g.guiWidth()),1,3);int width=(int)Math.ceil(WIDTH*scale),height=(int)Math.ceil(targetHeight*scale);
        if(view==null){String html=resource("hud.html").replace("{{CSS}}",kiru.swing.ui.ClientSkin.css()+resource("hud.css")+resource("vector-hud.css")).replace("{{FONT}}",Base64.getEncoder().encodeToString(font()));view=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),width,height,scale,html);}
        if(texture==null||view.width()!=width||view.height()!=height||view.scale()!=scale){view.resize(width,height,scale);if(texture!=null)mc.getTextureManager().release(TEXTURE);texture=new DynamicTexture(()->ClientBrand.name()+" HUD atlas",new NativeImage(width,height,true));mc.getTextureManager().register(TEXTURE,texture);restore=true;previous="";warmup=30;}atlasHeight=targetHeight;
        String json=cachedJson;boolean changed=!json.equals(previous);
        if(changed&&view.evaluate("typeof updateHud").equals("function")){
            if(previous.isEmpty())restore=true;
            view.evaluate("updateHud("+json+")");previous=json;
        }
        var upload=view.renderPremultipliedUpload(restore,true);if(upload!=null){com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,upload.x(),upload.y(),upload.width(),upload.height());restore=false;anchors=JsonParser.parseString(view.evaluate("JSON.stringify(Array.from(document.querySelectorAll('[data-native]')).map(function(n){var r=n.getBoundingClientRect();return {id:+n.dataset.native,x:r.left,y:r.top}}))")).getAsJsonArray();}
        if(upload!=null){var measured=JsonParser.parseString(view.evaluate("JSON.stringify(Array.from(document.querySelectorAll('section')).map(function(n){return {id:n.id,height:Math.ceil(Math.max.apply(null,Array.from(n.children).map(function(c){return c.getBoundingClientRect().bottom-n.getBoundingClientRect().top+parseFloat(getComputedStyle(c).marginBottom||0)}).concat([0]))+parseFloat(getComputedStyle(n).paddingBottom||0))}}))")).getAsJsonArray();for(var value:measured){var v=value.getAsJsonObject();var widget=HudLayout.Widget.valueOf(v.get("id").getAsString());int actual=v.get("height").getAsInt();for(var p:packed)if(p.widget()==widget&&actual>0&&Math.abs(actual-p.height())>1){var old=fitted.get(widget);fitted.put(widget,new Fit(p.width(),old==null?p.height():old.estimated(),Math.min(1024,actual)));nextCollect=0;}}}
        if(previous.isEmpty()||restore)return false;
        var drawing = new ArrayList<>(packed);
        drawing.sort(Comparator.<Panel>comparingInt(p -> HudLayout.panel(p.widget()).positioned ? 0 : p.widget()==HudLayout.Widget.STATUS ? 1 : 2)
                .thenComparingLong(p -> -(long) p.width() * p.height()));
        var requests = new ArrayList<HudPacking.Request>(drawing.size());
        for (var p : drawing) {
            var box = HudLayout.place(p.widget(), g, p.width(), p.height(), p.x(), p.y());
            boolean positioned = HudLayout.panel(p.widget()).positioned;
            boolean status = p.widget() == HudLayout.Widget.STATUS;
            if (status && !positioned) {
                int y = Math.clamp(PlayerStatusHud.bottom(g) - box.height(), 0, Math.max(0, g.guiHeight() - box.height()));
                box = new PanelLayout.Bounds(box.x(), y, box.width(), box.height(), box.scale());
            }
            requests.add(new HudPacking.Request(box, positioned, status));
        }
        double multiplier=kiru.swing.ui.UiScaling.hud(mc.getWindow().getWidth(),g.guiWidth(),kiru.swing.ui.UiOptions.current);
        float minimumScale=(float)(PanelLayout.MIN_SCALE*Math.clamp(multiplier,.1,4));
        if (layout == null || layout.width() != g.guiWidth() || layout.height() != g.guiHeight() || layout.minimumScale()!=minimumScale || !layout.requests().equals(requests)) {
            layout = new Layout(g.guiWidth(),g.guiHeight(),minimumScale,List.copyOf(requests),HudPacking.arrange(requests,g.guiWidth(),g.guiHeight(),minimumScale));
            packingCalculations++;
        }
        for (int index = 0; index < drawing.size(); index++) {
            var p = drawing.get(index);
            var box = layout.boxes().get(index);
            HudLayout.bounds.put(p.widget(), box);
            g.enableScissor(box.x(),box.y(),box.x()+box.width(),box.y()+box.height());try{
            ((kiru.swing.mixin.TransitionBlitAccessor)g).companion$blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,texture.getTextureView(),com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR),box.x(),box.y(),box.x()+Math.round(p.width()*box.scale()),box.y()+Math.round(p.height()*box.scale()),p.atlasX()/(float)WIDTH,(p.atlasX()+p.width())/(float)WIDTH,p.atlasY()/(float)atlasHeight,(p.atlasY()+p.height())/(float)atlasHeight,0xFFFFFFFF);
            for(var a:anchors){var anchor=a.getAsJsonObject();float ax=anchor.get("x").getAsFloat(),ay=anchor.get("y").getAsFloat();int id=anchor.get("id").getAsInt();if(ax<p.atlasX()||ax>=p.atlasX()+p.width()||ay<p.atlasY()||ay>=p.atlasY()+p.height()||id>=nativeDraws.size())continue;g.pose().pushMatrix();try{g.pose().translate(box.x()+(ax-p.atlasX())*box.scale(),box.y()+(ay-p.atlasY())*box.scale());g.pose().scale(box.scale(),box.scale());nativeDraws.get(id).painter().draw(g);}finally{g.pose().popMatrix();}}
        }finally{g.disableScissor();}}
        return true;
    }
    private static byte[] font()throws Exception{try(var in=WebHud.class.getResourceAsStream("/assets/kiru/font/ui.ttf")){return Objects.requireNonNull(in).readAllBytes();}}
    private static String resource(String name)throws Exception{try(var in=WebHud.class.getResourceAsStream("/assets/kiru/web/"+name)){return new String(Objects.requireNonNull(in).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}}
    public static void close(){if(texture!=null){Minecraft.getInstance().getTextureManager().release(TEXTURE);texture=null;}if(view!=null){view.close();view=null;}panels.clear();nativeDraws.clear();packed=List.of();fitted.clear();layout=null;modelDirty=true;cachedJson="";previous="";nextCollect=0;restore=true;}
    private WebHud(){}
}

