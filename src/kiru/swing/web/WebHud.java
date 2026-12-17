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
    private record Anchor(int id,float x,float y){}
    private static final EnumMap<HudLayout.Widget,List<Anchor>> anchors=new EnumMap<>(HudLayout.Widget.class);
    private static final List<Panel> drawing=new ArrayList<>();
    private static long nextPoll;
    private static UltralightView view;
    private static DynamicTexture texture;
    private static boolean collecting,failed,restore=true;
    private static long nextCollect;
    private static String previous="";
    private static String cachedJson="";
    private static final HudDocument document = new HudDocument();
    private static final List<Panel> packed=new ArrayList<>();
    private static final EnumSet<HudLayout.Widget> positionedPanels = EnumSet.noneOf(HudLayout.Widget.class);
    private static int cachedHeight=256,warmup;
    private static boolean modelDirty=true,lastPreview;
    private record Fit(int width,int estimated,int actual){}
    private record Layout(int width, int height,float minimumScale,List<HudPacking.Request> requests, List<PanelLayout.Bounds> boxes) {}
    private static Layout layout;
    private static boolean layoutDirty=true,lastSidebar;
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
    public static String staffHead(int member){
        int index=nativeDraws.size();
        nativeDraws.add(new Native(g->net.minecraft.client.gui.components.PlayerFaceExtractor.extractRenderState(g,kiru.swing.modules.StaffWatch.face(member),0,0,12)));
        return "<i class='staff-head' data-native='"+index+"'></i>";
    }
    public static String header(String title,String right){
        String lower=title.toLowerCase(java.util.Locale.ROOT);
        String id=lower.contains("inventaire")?"inventory":lower.contains("fabrication")?"crafting":lower.contains("pioche")||lower.contains("objectif")?"objectives":lower.contains("minerai")?"alerts":lower.contains("joueur")?"playerstatus":"session";
        return "<header><span class='hud-heading'>"+kiru.swing.ui.ModuleIdentity.svg(id)+"<span class='eyebrow'>"+text(title)+"</span></span><span class='muted'>"+text(right)+"</span></header>";
    }
    public static String row(String icon,String title,String amount,double progress){return "<div class='row'>"+icon+"<div class='row-copy'><div class='row-label'>"+title+"</div>"+(progress>=0?"<div class='track'><b style='width:"+Math.clamp(progress*100,0,100)+"%'></b></div>":"")+"</div><strong class='count'>"+text(amount)+"</strong></div>";}
    public static void panel(HudLayout.Widget widget,PanelLayout.Bounds box,int width,int height,String html){var fit=fitted.get(widget);if(fit!=null&&(fit.width()!=width||fit.estimated()!=height)){fitted.remove(widget);fit=null;}int actual=fit!=null&&fit.width()==width&&fit.estimated()==height?fit.actual():height;panels.add(new Panel(widget,width,actual,box.x(),box.y(),html,0,0));}
    public static boolean behindMenu(){
        var screen=Minecraft.getInstance().gui.screen();
        return (screen instanceof kiru.swing.modules.HubScreen || screen instanceof kiru.swing.hud.SettingsScreen) && WebUi.active(screen);
    }
    public static boolean draw(GuiGraphicsExtractor g,boolean preview,Runnable collect){
        var mc=Minecraft.getInstance();
        if(failed||!WebUi.enabled()||!kiru.swing.ui.UiOptions.current.webHud||mc.player==null){invalidate();return false;}
        if(!preview&&(mc.gui.hud.isHidden()||!kiru.swing.hud.HudLayout.gameplay(mc.gui.screen())&&!behindMenu())){invalidate();return true;}
        try{
            if(lastPreview!=preview){lastPreview=preview;nextCollect=0;}
            if(level!=mc.level||guiWidth!=g.guiWidth()||guiHeight!=g.guiHeight()){nextCollect=0;level=mc.level;guiWidth=g.guiWidth();guiHeight=g.guiHeight();}
            if(System.nanoTime()>=nextCollect){panels.clear();nativeDraws.clear();collecting=true;try{collect.run();}finally{collecting=false;}nextCollect=System.nanoTime()+50_000_000L;modelDirty=true;}
            return paint(g);
        }catch(Exception|LinkageError failure){collecting=false;failed=true;System.getLogger("MineriteCompanion").log(System.Logger.Level.ERROR,"HUD renderer unavailable, using native HUD",failure);close();return false;}
    }
    private static void rebuildDocument() {
        int x=0, y=0, rowHeight=0;
        boolean rearrange = packed.size()!=panels.size();
        document.begin();
        for (int i=0; i<panels.size(); i++) {
            var p=panels.get(i);
            if (p.width()>WIDTH) throw new IllegalStateException("HUD panel exceeds atlas width");
            if (x+p.width()>WIDTH) { x=0; y+=rowHeight+4; rowHeight=0; }
            var s=HudLayout.panel(p.widget());
            double opacity=s.opacity*(p.widget()==HudLayout.Widget.STATUS?PlayerStatusHud.settings().opacity:1);
            document.panel(p.widget(), x, y, p.width(), p.height(), p.html(), HudLayout.style(p.widget()),
                s.background, opacity, s.border, s.rounded);
            var old=i<packed.size()?packed.get(i):null;
            if (old==null || old.widget()!=p.widget() || old.width()!=p.width() || old.height()!=p.height()
                    || old.x()!=p.x() || old.y()!=p.y() || old.atlasX()!=x || old.atlasY()!=y) {
                var placed=new Panel(p.widget(),p.width(),p.height(),p.x(),p.y(),"",x,y);
                if (old==null) packed.add(placed); else packed.set(i,placed);
                rearrange=true;
            }
            rearrange |= s.positioned ? positionedPanels.add(p.widget()) : positionedPanels.remove(p.widget());
            x+=p.width()+4;
            rowHeight=Math.max(rowHeight,p.height());
        }
        while (packed.size()>panels.size()) packed.removeLast();
        int needed=y+rowHeight+4,targetHeight=256;
        while (targetHeight<needed) targetHeight*=2;
        if (targetHeight>2048) throw new IllegalStateException("HUD atlas capacity exceeded");
        cachedJson=document.finish();
        cachedHeight=targetHeight;
        modelDirty=false;
        // Changes to the native screen, player status and editor can move an otherwise identical panel.
        layoutDirty=true;
        if (!rearrange) return;
        drawing.clear();
        drawing.addAll(packed);
        drawing.sort(Comparator.comparingInt(p -> positionedPanels.contains(p.widget()) ? -1 : switch(p.widget()){
            case STATUS, COORDINATES -> 0;
            case FPS, BALANCE -> 1;
            case BPS, GEMS -> 2;
            case PRESTIGE, STAFF, CRATE_LOOT -> 3;
            case SESSION, OBJECTIVES -> 4;
            case INVENTORY, CRAFT -> 5;
            case ALERTS -> 6;
        }));
    }

    private static boolean paint(GuiGraphicsExtractor g)throws Exception{
        if(panels.isEmpty())return true;
        if (modelDirty) rebuildDocument();
        int targetHeight=cachedHeight;var mc=Minecraft.getInstance();double scale=Math.clamp(mc.getWindow().getWidth()/(double)Math.max(1,g.guiWidth()),1,3);int width=(int)Math.ceil(WIDTH*scale),height=(int)Math.ceil(targetHeight*scale);
        if(view==null){String html=resource("hud.html").replace("{{CSS}}",kiru.swing.ui.ClientSkin.css()+resource("hud.css")).replace("{{FONT}}",Base64.getEncoder().encodeToString(font()));view=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),width,height,scale,html);}
        if(texture==null||view.width()!=width||view.height()!=height||view.scale()!=scale){view.resize(width,height,scale);if(texture!=null)mc.getTextureManager().release(TEXTURE);texture=new DynamicTexture(()->ClientBrand.name()+" HUD atlas",new NativeImage(width,height,true));mc.getTextureManager().register(TEXTURE,texture);restore=true;previous="";warmup=30;}atlasHeight=targetHeight;
        String json=cachedJson;boolean changed=!json.equals(previous);
        if(changed&&(!previous.isEmpty()||view.evaluate("typeof updateHud").equals("function"))){
            if(previous.isEmpty())restore=true;
            view.evaluate("updateHud("+json+")");previous=json;
        }
        // The HUD document has no autonomous animations. Keep the existing texture
        // between updates. Pump initial loads and late font/layout changes as well.
        long now=System.nanoTime();
        UltralightView.Upload upload=null;
        if(changed||restore||warmup>0||now>=nextPoll){
            upload=view.renderPremultipliedUpload(restore,true);
            if(warmup>0)warmup--;
            nextPoll=now+view.textPollNanos();
        }
        if(upload!=null){
            com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,upload.x(),upload.y(),upload.width(),upload.height());
            if(!previous.isEmpty()) measure(restore);
            restore=false;
        }
        if(previous.isEmpty()||restore)return false;
        boolean sidebar=mc.level!=null&&mc.level.getScoreboard().getDisplayObjective(net.minecraft.world.scores.DisplaySlot.SIDEBAR)!=null;
        double multiplier=kiru.swing.ui.UiScaling.hud(mc.getWindow().getWidth(),g.guiWidth(),kiru.swing.ui.UiOptions.current);
        float minimumScale=(float)(PanelLayout.MIN_SCALE*Math.clamp(multiplier,.1,4));
        if (layoutDirty || lastPreview || sidebar!=lastSidebar || layout==null || layout.minimumScale()!=minimumScale
                || layout.width()!=g.guiWidth() || layout.height()!=g.guiHeight() || kiru.swing.addons.JavaAddons.hasHudLayout()) {
            arrange(g,sidebar,minimumScale);
        }
        var sampler=com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR);
        for (int index = 0; index < drawing.size(); index++) {
            var p = drawing.get(index);
            var box = layout.boxes().get(index);
            HudLayout.bounds.put(p.widget(), box);
            g.enableScissor(box.x(),box.y(),box.x()+box.width(),box.y()+box.height());try{
                ((kiru.swing.mixin.TransitionBlitAccessor)g).companion$blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,texture.getTextureView(),sampler,box.x(),box.y(),box.x()+Math.round(p.width()*box.scale()),box.y()+Math.round(p.height()*box.scale()),p.atlasX()/(float)WIDTH,(p.atlasX()+p.width())/(float)WIDTH,p.atlasY()/(float)atlasHeight,(p.atlasY()+p.height())/(float)atlasHeight,0xFFFFFFFF);
                for(var a:anchors.getOrDefault(p.widget(),List.of())){
                    if(a.id()>=nativeDraws.size())continue;
                    g.pose().pushMatrix();
                    try{
                        g.pose().translate(box.x()+a.x()*box.scale(),box.y()+a.y()*box.scale());
                        g.pose().scale(box.scale(),box.scale());
                        nativeDraws.get(a.id()).painter().draw(g);
                    }finally{g.pose().popMatrix();}
                }
            }finally{g.disableScissor();}
        }
        return true;
    }

    private static void measure(boolean force) {
        String metrics=view.evaluate(force?"measureHud(true)":"measureHud(false)");
        if(metrics.isEmpty())return;
        var data=JsonParser.parseString(metrics).getAsJsonArray();
        anchors.clear();
        for(var value:data.get(1).getAsJsonArray()){
            var pos=value.getAsJsonArray();
            float ax=pos.get(1).getAsFloat(),ay=pos.get(2).getAsFloat();
            for(var panel:packed){
                float dx=ax-panel.atlasX(),dy=ay-panel.atlasY();
                if(dx<0||dy<0||dx>=panel.width()||dy>=panel.height())continue;
                anchors.computeIfAbsent(panel.widget(),k->new ArrayList<>()).add(new Anchor(pos.get(0).getAsInt(),dx,dy));
                break;
            }
        }
        for(var value:data.get(0).getAsJsonArray()){
            var v=value.getAsJsonArray();
            var widget=HudLayout.Widget.valueOf(v.get(0).getAsString());
            int actual=v.get(1).getAsInt();
            for(var p:packed)if(p.widget()==widget&&actual>0&&Math.abs(actual-p.height())>1){
                var old=fitted.get(widget);
                fitted.put(widget,new Fit(p.width(),old==null?p.height():old.estimated(),Math.min(1024,actual)));
                nextCollect=0;
            }
        }
    }

    private static void arrange(GuiGraphicsExtractor g,boolean sidebar,float minimumScale) {
        layoutDirty=false;
        lastSidebar=sidebar;
        var requests = new ArrayList<HudPacking.Request>(drawing.size());
        int margin=7,gap=4,left=margin,right=margin;
        int leftBottom=g.guiHeight()-margin,rightBottom=leftBottom;
        for (var p : drawing) {
            var box = HudLayout.place(p.widget(), g, p.width(), p.height(), p.x(), p.y());
            boolean positioned = HudLayout.panel(p.widget()).positioned;
            boolean status = p.widget() == HudLayout.Widget.STATUS;
            if(!positioned){
                int x=box.x(),y=box.y();
                switch(p.widget()){
                    case STATUS -> y=PlayerStatusHud.bottom(g)-box.height();
                    case FPS,BPS,STAFF,CRATE_LOOT -> {
                        x=margin;
                        y=left;
                        left+=box.height()+gap;
                    }
                    case COORDINATES,BALANCE,GEMS,PRESTIGE -> {
                        x=g.guiWidth()-margin-box.width();
                        y=right;
                        right+=box.height()+gap;
                    }
                    case SESSION,INVENTORY -> {
                        x=margin;
                        y=leftBottom-box.height();
                        leftBottom=y-gap;
                    }
                    case CRAFT,OBJECTIVES -> {
                        // The objectives panel already measures server scoreboard text.
                        if(!sidebar){
                            x=g.guiWidth()-margin-box.width();
                            y=rightBottom-box.height();
                            rightBottom=y-gap;
                        }
                    }
                    case ALERTS -> {
                        if(lastPreview){
                            x=(g.guiWidth()-box.width())/2;
                            y=g.guiHeight()/3;
                        }
                    }
                }
                box=new PanelLayout.Bounds(Math.clamp(x,0,Math.max(0,g.guiWidth()-box.width())),
                    Math.clamp(y,0,Math.max(0,g.guiHeight()-box.height())),box.width(),box.height(),box.scale());
            }
            layoutDirty|=!HudLayout.sizeSettled(p.widget(),p.width(),p.height());
            requests.add(new HudPacking.Request(box, positioned, status));
        }
        if (layout == null || layout.width() != g.guiWidth() || layout.height() != g.guiHeight() || layout.minimumScale()!=minimumScale || !layout.requests().equals(requests)) {
            layout = new Layout(g.guiWidth(),g.guiHeight(),minimumScale,List.copyOf(requests),HudPacking.arrange(requests,g.guiWidth(),g.guiHeight(),minimumScale));
            packingCalculations++;
        }
    }
    private static byte[] font()throws Exception{try(var in=WebHud.class.getResourceAsStream("/assets/kiru/font/ui.ttf")){return Objects.requireNonNull(in).readAllBytes();}}
    private static String resource(String name)throws Exception{try(var in=WebHud.class.getResourceAsStream("/assets/kiru/web/"+name)){return new String(Objects.requireNonNull(in).readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}}
    public static void close(){
        if(texture!=null){Minecraft.getInstance().getTextureManager().release(TEXTURE);texture=null;}
        if(view!=null){view.close();view=null;}
        panels.clear();
        nativeDraws.clear();
        packed.clear();
        positionedPanels.clear();
        document.clear();
        drawing.clear();
        anchors.clear();
        fitted.clear();
        layout=null;
        level=null;
        modelDirty=true;
        cachedJson="";
        previous="";
        nextCollect=0;
        restore=true;
    }
    private WebHud(){}
}

