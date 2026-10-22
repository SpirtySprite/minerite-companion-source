package kiru.swing.web;

import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class WebUi {
    public interface Host {Panel companionWebPanel();void companionWebPanel(Panel panel);}
    private static Panel panel(Screen screen){return screen instanceof Host host?host.companionWebPanel():null;}
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("minerite_companion","web_ui");
    private static UltralightView view;
    private static DynamicTexture texture;
    private static Panel owner;
    private static Screen ownerScreen;
    private static int heldButton=-1;
    private static boolean failed,restore;
    private static String document;
    private static long lastSync;
    private static boolean measuring;
    private static long uploadedPixels;
    private static final List<Double> frameSamples=new ArrayList<>();
    public static void measure(){frameSamples.clear();uploadedPixels=0;measuring=true;}
    public static String measured(){var sorted=frameSamples.stream().sorted().toList();measuring=false;return sorted.isEmpty()?"no frames":"frames="+sorted.size()+" p50_ms="+sorted.get(sorted.size()/2)+" p95_ms="+sorted.get(Math.min(sorted.size()-1,(int)(sorted.size()*.95)))+" transferred_pixels="+uploadedPixels;}
    private static String previous="";
    private static JsonArray anchors=new JsonArray();
    public interface IconPainter {void draw(GuiGraphicsExtractor g,String id,int x,int y,int size);}
    public record Panel(Supplier<JsonObject> model,BiConsumer<String,String> action,Function<String,ItemStack> icon,IconPainter painter){}
    public static boolean enabled(){return !failed&&!Boolean.getBoolean("companion.web.disabled")&&kiru.swing.ui.UiOptions.current.webUi&&System.getProperty("companion.web.sdk")!=null;}
    public static void attach(Screen screen,Supplier<JsonObject> model,BiConsumer<String,String> action){attach(screen,model,action,id->ItemStack.EMPTY);}
    public static void attach(Screen screen,Supplier<JsonObject> model,BiConsumer<String,String> action,Function<String,ItemStack> icon){if(enabled())((Host)screen).companionWebPanel(new Panel(model,action,icon,null));}
    public static void attachPainted(Screen screen,Supplier<JsonObject> model,BiConsumer<String,String> action,IconPainter painter){if(enabled())((Host)screen).companionWebPanel(new Panel(model,action,id->ItemStack.EMPTY,painter));}
    public static JsonObject object(Object...values){var out=new JsonObject();for(int i=0;i<values.length;i+=2){Object v=values[i+1];String key=(String)values[i];if(v instanceof JsonElement e)out.add(key,e);else if(v instanceof Number n)out.addProperty(key,n);else if(v instanceof Boolean b)out.addProperty(key,b);else out.addProperty(key,Objects.toString(v,""));}return out;}
    public static JsonObject page(String kind,String title,String subtitle){var ui=kiru.swing.ui.UiOptions.current;return object("kind",kind,"title",title,"subtitle",kiru.swing.i18n.FrenchUI.text(subtitle),"accent",String.format("#%06x",ui.accentColor()&0xFFFFFF),"light",ui.light(),"motion",ui.animations&&ui.menuAnimations,"layout",ui.layout.name(),"surface",ui.cardStyle.name(),"radius",ui.radius,"opacity",ui.opacity,"nativeIcons",Minecraft.getInstance().level!=null,"background",color(ui.tint(0xFF0C1019)),"panel",color(ui.tint(0xFF10141C)),"ink",color(ui.text()),"muted",color(ui.muted()),"line",color(ui.line()),"dim",ui.dim);}
    private static String color(int value){return String.format("#%06x",value&0xFFFFFF);}
    public static boolean active(Screen screen){return enabled()&&panel(screen)!=null;}
    private static String resource(String name)throws Exception {try(var in=WebUi.class.getResourceAsStream(name)){if(in==null)throw new IllegalStateException("Missing web UI resource: "+name);return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}}
    private static String data(String name)throws Exception {try(var in=WebUi.class.getResourceAsStream(name)){if(in==null)throw new IllegalStateException(name);return Base64.getEncoder().encodeToString(in.readAllBytes());}}
    private static void prepare(Screen screen)throws Exception {
        var client=Minecraft.getInstance();int w=Math.max(1,client.getWindow().getWidth()),h=Math.max(1,client.getWindow().getHeight());double scale=kiru.swing.ui.UiScaling.menu(w,screen.width,kiru.swing.ui.UiOptions.current);if(view!=null&&heldButton>=0)scale=view.scale();
        if(view==null){if(document==null)document=resource("/assets/kiru/web/interface.html").replace("{{CSS}}",resource("/assets/kiru/web/interface.css")).replace("{{SCRIPT}}",resource("/assets/kiru/web/interface.js")).replace("{{FONT}}",data("/assets/kiru/font/ui.ttf")).replace("{{LOGO}}",data("/assets/kiru/textures/ui/minerite.png"));view=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),w,h,scale,document);}
        boolean resized=view.width()!=w||view.height()!=h;
        view.resize(w,h,scale);
        if(texture==null||resized){if(texture!=null)client.getTextureManager().release(TEXTURE);texture=new DynamicTexture(()->"Companion web interface",new NativeImage(w,h,true));client.getTextureManager().register(TEXTURE,texture);restore=true;}
        var next=panel(screen);if(ownerScreen!=screen){ownerScreen=screen;heldButton=-1;screen.setDragging(false);previous="";anchors=new JsonArray();view.evaluate("window.resetPage&&window.resetPage()");lastSync=0;}owner=next;
    }
    public static void initialize(){
        WebRuntime.initialize();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{var screen=client.gui.screen();if(!active(screen))return;try{prepare(screen);String pending=view.evaluate("window.takeEvents?window.takeEvents():'[]'");var events=JsonParser.parseString(pending).getAsJsonArray();if(events.size()>128)throw new IllegalStateException("Too many UI events");var panel=owner;for(var element:events){if(client.gui.screen()!=screen||panel(screen)!=panel)break;var event=element.getAsJsonObject();String id=event.get("id").getAsString(),value=event.get("value").getAsString();if(id.length()<=128&&value.length()<=1024){panel.action.accept(id,value);lastSync=0;}}if(client.gui.screen()==screen)sync(screen);}catch(Exception|LinkageError failure){fail(failure);}});
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->{WebHud.close();close();});
    }
    private static void sync(Screen screen){if(System.nanoTime()-lastSync<100_000_000L)return;lastSync=System.nanoTime();String json=panel(screen).model.get().toString();if(!json.equals(previous)&&view.evaluate("typeof window.updatePage").equals("function")){view.evaluate("window.updatePage("+json+")");previous=json;}}
    public static boolean render(Screen screen,GuiGraphicsExtractor g){
        if(!active(screen))return false;
        try{
            prepare(screen);sync(screen);
            if(Minecraft.getInstance().level==null)Minecraft.getInstance().gameRenderer.panorama().extractRenderState(g,screen.width,screen.height);else g.fill(0,0,screen.width,screen.height,0x8506080C);
            long paintStart=System.nanoTime();var upload=view.renderUpload(restore);
            if(upload!=null){com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,upload.x(),upload.y(),upload.width(),upload.height());restore=false;String boxes=view.evaluate("window.iconBoxes?window.iconBoxes():'[]'");anchors=JsonParser.parseString(boxes).getAsJsonArray();}
            if(measuring&&Boolean.getBoolean("companion.web.interactions")&&System.nanoTime()-paintStart>20_000_000L)System.out.println("UI_SLOW_FRAME update="+view.lastUpdateNanos/1e6+" raster="+view.lastRasterNanos/1e6+" transfer="+view.lastTransferNanos/1e6+" total="+(System.nanoTime()-paintStart)/1e6+" damage="+(upload==null?"none":upload.width()+"x"+upload.height()));
            if(measuring){frameSamples.add((System.nanoTime()-paintStart)/1_000_000.0);uploadedPixels+=upload==null?0:(long)upload.width()*upload.height();}

            g.blit(texture.getTextureView(),texture.getSampler(),0,0,screen.width,screen.height,0,1,0,1);
            float sx=(float)(screen.width*view.scale()/view.width()),sy=(float)(screen.height*view.scale()/view.height());
            for(var anchor:anchors){var box=anchor.getAsJsonObject();String id=box.get("id").getAsString();float x=box.get("x").getAsFloat()*sx,y=box.get("y").getAsFloat()*sy,size=box.get("size").getAsFloat()*Math.min(sx,sy);if(owner.painter!=null){owner.painter.draw(g,id,Math.round(x),Math.round(y),Math.round(size));continue;}if(Minecraft.getInstance().level==null)continue;var stack=owner.icon.apply(id);if(stack==null||stack.isEmpty())continue;g.pose().pushMatrix();try{g.pose().translate(x,y);g.pose().scale(size/16,size/16);g.item(stack,0,0);}finally{g.pose().popMatrix();}}
            return true;
        }catch(Exception|LinkageError failure){fail(failure);return false;}
    }
    private static void fail(Throwable failure){failed=true;System.getLogger("MineriteCompanion").log(System.Logger.Level.ERROR,"Web interface unavailable, using native menus",failure);close();}
    public static void close(){if(texture!=null){Minecraft.getInstance().getTextureManager().release(TEXTURE);texture=null;}if(view!=null){view.close();view=null;}owner=null;ownerScreen=null;heldButton=-1;screenReset();previous="";anchors=new JsonArray();}
    private static void screenReset(){var screen=Minecraft.getInstance().gui.screen();if(screen!=null)screen.setDragging(false);}
    public static void removed(Screen screen){if(panel(screen)==owner){owner=null;previous="";anchors=new JsonArray();}}
    public static boolean mouse(Screen screen,int type,double x,double y,int button){
        if(!active(screen)||view==null||owner!=panel(screen))return false;
        if(type==1){heldButton=button;screen.setDragging(button==0);}int effective=type==0?heldButton:button;
        view.mouse(type,x*view.width()/screen.width/view.scale(),y*view.height()/screen.height/view.scale(),effective==0?1:effective==1?3:effective==2?2:0);
        if(type==2){heldButton=-1;screen.setDragging(false);}return true;
    }
    public static boolean wheel(Screen screen,double x,double y,double dx,double dy){
        if(!active(screen)||view==null||owner!=panel(screen))return false;
        mouse(screen,0,x,y,-1);view.scroll((int)Math.clamp(dx*48,-960,960),(int)Math.clamp(dy*48,-960,960));return true;
    }
    public static boolean key(Screen screen,KeyEvent event,boolean down){if(!active(screen)||view==null||owner!=panel(screen))return false;if(down&&event.key()==256){if(!view.evaluate("window.escapePage?window.escapePage():false").equals("true"))screen.onClose();return true;}if(down&&(event.modifiers()&2)!=0){if(event.key()==86){String text=Minecraft.getInstance().keyboardHandler.getClipboard();if(text.length()>16384)text=text.substring(0,16384);view.evaluate("window.pasteText("+new Gson().toJson(text)+")");return true;}if(event.key()==67||event.key()==88){String text=view.evaluate("window.selectedText("+(event.key()==88)+")");if(!text.isEmpty())Minecraft.getInstance().keyboardHandler.setClipboard(text);return true;}}int key=switch(event.key()){case 258->9;case 257,335->13;case 259->8;case 261->46;case 262->39;case 263->37;case 264->40;case 265->38;case 268->36;case 269->35;default->event.key();};int mods=event.modifiers();view.key(down?2:1,key,((mods&1)!=0?8:0)|((mods&2)!=0?2:0)|((mods&4)!=0?1:0)|((mods&8)!=0?4:0));return true;}
    public static boolean character(Screen screen,CharacterEvent event){if(!active(screen)||view==null||owner!=panel(screen))return false;if(event.codepoint()!=10&&event.codepoint()!=13)view.character(event.codepointAsString());return true;}
    private WebUi(){}
}
