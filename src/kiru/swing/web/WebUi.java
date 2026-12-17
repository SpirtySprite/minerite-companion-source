package kiru.swing.web;

import kiru.swing.ui.ClientBrand;

import com.google.gson.*;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.*;
import java.util.*;
import java.util.function.*;
import java.util.concurrent.CompletableFuture;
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
    private static boolean failed,restore,nativeInput,lastHidden;
    private static CompletableFuture<Void> runtime;
    private static CompletableFuture<String> pageSource;
    private static long nextPaint;
    private static boolean inputPending;
    private static long lastSync;
    private static boolean measuring;
    private static long uploadedPixels;
    private static final List<Double> frameSamples=new ArrayList<>();
    public static void measure(){frameSamples.clear();uploadedPixels=0;measuring=true;}
    public static String measured(){var sorted=frameSamples.stream().sorted().toList();measuring=false;return sorted.isEmpty()?"no frames":"frames="+sorted.size()+" p50_ms="+sorted.get(sorted.size()/2)+" p95_ms="+sorted.get(Math.min(sorted.size()-1,(int)(sorted.size()*.95)))+" transferred_pixels="+uploadedPixels;}
    private static String previous="";
    private static final Map<Screen,JsonObject> browsePlaces=new WeakHashMap<>();
    private static JsonArray anchors=new JsonArray(),surfaces=new JsonArray(),controls=new JsonArray();
    public interface InputHost {
        /** True only for editors that invalidate their entire model explicitly on every change. */
        default boolean webModelUnchanged(){return false;}
        default boolean webMouse(int type,double x,double y,int button){return false;}
        default boolean webWheel(double x,double y,double dx,double dy){return false;}
        default boolean webKey(KeyEvent event,boolean down){return false;}
        default boolean webCharacter(CharacterEvent event){return false;}
    }
    public interface SurfaceHost {
        default boolean canvasOnly(){return false;}
        default void closeWebSurfaces(){}
        default void drawWebSurface(GuiGraphicsExtractor g,String id,int x,int y,int width,int height){}
        default void drawWebBackground(GuiGraphicsExtractor g,int mouseX,int mouseY){}
    }
    public static boolean nativeInput(java.util.function.BooleanSupplier action){boolean was=nativeInput;nativeInput=true;try{return action.getAsBoolean();}finally{nativeInput=was;}}
    public static boolean controlContains(Screen screen,double x,double y){if(view==null)return false;double a=x*view.width()/screen.width/view.scale(),b=y*view.height()/screen.height/view.scale();for(var v:controls){var r=v.getAsJsonObject();if(a>=r.get("x").getAsDouble()&&a<r.get("x").getAsDouble()+r.get("w").getAsDouble()&&b>=r.get("y").getAsDouble()&&b<r.get("y").getAsDouble()+r.get("h").getAsDouble())return true;}return false;}
    public interface IconPainter {void draw(GuiGraphicsExtractor g,String id,int x,int y,int size);}
    public record Panel(Supplier<JsonObject> model,BiConsumer<String,String> action,Function<String,ItemStack> icon,IconPainter painter){}
    public static boolean enabled(){
        if(failed||!kiru.swing.ui.UiOptions.current.webUi||Boolean.getBoolean("companion.web.disabled"))return false;
        if(runtime!=null&&!runtime.isDone())runtime.join();
        return System.getProperty("companion.web.sdk")!=null;
    }
    public static void attach(Screen screen,Supplier<JsonObject> model,BiConsumer<String,String> action){attach(screen,model,action,id->ItemStack.EMPTY);}
    public static void attach(Screen screen,Supplier<JsonObject> model,BiConsumer<String,String> action,Function<String,ItemStack> icon){if(enabled())((Host)screen).companionWebPanel(new Panel(model,action,icon,null));}
    public static void attachPainted(Screen screen,Supplier<JsonObject> model,BiConsumer<String,String> action,IconPainter painter){if(enabled())((Host)screen).companionWebPanel(new Panel(model,action,id->ItemStack.EMPTY,painter));}
    public static JsonObject object(Object...values){var out=new JsonObject();for(int i=0;i<values.length;i+=2){Object v=values[i+1];String key=(String)values[i];if(v instanceof JsonElement e)out.add(key,e);else if(v instanceof Number n)out.addProperty(key,n);else if(v instanceof Boolean b)out.addProperty(key,b);else out.addProperty(key,Objects.toString(v,""));}return out;}
    static JsonObject chrome() {
        var ui = kiru.swing.ui.UiOptions.current;
        return object("brand", ClientBrand.name(), "theme", ui.theme.name(),
            "accent", color(ui.accentColor()), "light", ui.light(), "contrast", ui.highContrast,
            "background", color(ui.tint(kiru.swing.ui.ClientSkin.CANVAS)),
            "panel", color(ui.tint(kiru.swing.ui.ClientSkin.PANEL)),
            "raised", color(ui.tint(kiru.swing.ui.ClientSkin.RAISED)),
            "ink", color(ui.text()), "muted", color(ui.muted()), "line", color(ui.line()), "radius", ui.radius);
    }
    public static JsonObject page(String kind, String title, String subtitle) {
        var ui = kiru.swing.ui.UiOptions.current;
        var model = chrome();
        model.addProperty("kind", kind);
        model.addProperty("inWorld", Minecraft.getInstance().level != null);
        model.addProperty("title", title);
        model.addProperty("subtitle", kiru.swing.i18n.FrenchUI.text(subtitle));
        model.addProperty("gameTransitions",true);
        model.addProperty("switchMillis",ui.switchMillis);
        model.addProperty("controlMillis",ui.animations&&ui.controlAnimations?ui.controlMillis:0);
        model.addProperty("motionStyle",ui.motion.name());
        model.addProperty("motion", ui.animations && ui.menuAnimations);
        model.addProperty("layout", ui.layout.name());
        model.addProperty("surface", ui.cardStyle.name());
        model.addProperty("opacity", ui.opacity);
        model.addProperty("nativeIcons", Minecraft.getInstance().level != null);
        model.addProperty("dim", ui.dim);
        return model;
    }
    public static String labelMarkup(String text){var out=new StringBuilder();for(int cp:text.codePoints().toArray()){String ch=new String(Character.toChars(cp));if(Character.getType(cp)==Character.PRIVATE_USE||cp>=0xA000&&cp<=0xBFFF){int width=Minecraft.getInstance().font.width(ch);out.append("<i data-native-glyph='"+kiru.swing.web.WebHud.escape(ch)+"' style='display:inline-block;width:"+width+"px;height:10px;vertical-align:baseline'></i>");}else out.append(kiru.swing.web.WebHud.escape(ch));}return out.toString();}
    private static String color(int value){return "#" + java.util.HexFormat.of().toHexDigits(value,6);}
    public static boolean active(Screen screen){return panel(screen)!=null&&enabled();}
    public static void invalidate(Screen screen){if(ownerScreen==screen)lastSync=0;}
    public static boolean rangeFocused(Screen screen){
        return view!=null&&ownerScreen==screen&&"true".equals(view.evaluate("document.activeElement.matches('input[type=range]')"));
    }
    public static void blurControl(Screen screen){
        if(view!=null&&ownerScreen==screen)view.evaluate("if(document.activeElement)document.activeElement.blur()");
    }
    static String resource(String name)throws Exception {try(var in=WebUi.class.getResourceAsStream(name)){if(in==null)throw new IllegalStateException("Missing web UI resource: "+name);return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);}}
    static String data(String name)throws Exception {try(var in=WebUi.class.getResourceAsStream(name)){if(in==null)throw new IllegalStateException(name);return Base64.getEncoder().encodeToString(in.readAllBytes());}}
    private static double heldScale=1;
    private static void prepare(Screen screen)throws Exception {
        var client=Minecraft.getInstance();int w=Math.max(1,client.getWindow().getWidth()),h=Math.max(1,client.getWindow().getHeight());double scale=kiru.swing.ui.UiScaling.menu(w,screen.width,kiru.swing.ui.UiOptions.current);if(view!=null&&heldButton>=0)scale=heldScale;
        else heldScale=scale;
        var raster=kiru.swing.ui.UiScaling.raster(w,h,scale);
        w=raster.width();h=raster.height();scale=raster.scale();
        if(view==null){
            String html=pageSource==null?null:pageSource.join();
            if(html==null)html=buildDocument();
            view=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),w,h,scale,html);
        }
        boolean resized=view.width()!=w||view.height()!=h;
        if(view.scale()!=scale)restore=true;
        view.resize(w,h,scale);
        if(texture==null||resized){if(texture!=null)client.getTextureManager().release(TEXTURE);texture=new DynamicTexture(()->ClientBrand.name()+" web interface",new NativeImage(w,h,true));client.getTextureManager().register(TEXTURE,texture);restore=true;}
        var next=panel(screen);if(ownerScreen!=screen){view.focus(true);ownerScreen=screen;surfaces=new JsonArray();controls=new JsonArray();restore=true;heldButton=-1;screen.setDragging(false);previous="";anchors=new JsonArray();view.evaluate("window.resetPage&&window.resetPage()");lastSync=0;}owner=next;
    }
    private static String buildDocument() throws Exception {
        String css = kiru.swing.ui.ClientSkin.css() + resource("/assets/kiru/web/interface.css")
            + resource("/assets/kiru/web/vector.css") + resource("/assets/kiru/web/library.css")
            + resource("/assets/kiru/web/summit.css") + resource("/assets/kiru/web/locker.css")
            + resource("/assets/kiru/web/bindings.css");
        String script = resource("/assets/kiru/web/interface.js") + kiru.swing.ui.ModuleIdentity.script()
            + resource("/assets/kiru/web/library.js") + resource("/assets/kiru/web/vector.js")
            + resource("/assets/kiru/web/bindings.js") + resource("/assets/kiru/web/locker.js");
        return MenuDocument.assemble(resource("/assets/kiru/web/interface.html"), css, script,
            data("/assets/kiru/font/ui.ttf"), data("/assets/kiru/web/summit.png"), data("/assets/kiru/textures/ui/vector.png"));
    }
    public static void initialize(){
        // Start file verification early. No UI, native browser or GPU calls run on the worker.
        runtime=CompletableFuture.runAsync(WebRuntime::initialize);
        pageSource=runtime.thenApplyAsync(unused->{
            if(System.getProperty("companion.web.sdk")==null||Boolean.getBoolean("companion.web.disabled"))return null;
            try {return buildDocument();}
            catch(Exception failure){throw new java.util.concurrent.CompletionException(failure);}
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(client->{var screen=client.gui.screen();if(!active(screen))return;try{prepare(screen);dispatch(screen);if(client.gui.screen()==screen)sync(screen);}catch(Exception|LinkageError failure){fail(failure);}});
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->{kiru.swing.ui.MenuTransitions.shutdown();WebContainers.close();WebHud.close();close();});
    }
    private static void dispatch(Screen screen){var client=Minecraft.getInstance();String pending=view.evaluate("window.takeEvents?window.takeEvents():'[]'");if(pending.equals("[]"))return;var events=JsonParser.parseString(pending).getAsJsonArray();if(events.size()>128)throw new IllegalStateException("Too many UI events");var panel=owner;for(var element:events){if(client.gui.screen()!=screen||panel(screen)!=panel)break;var event=element.getAsJsonObject();String id=event.get("id").getAsString(),value=event.get("value").getAsString();if(id.length()<=512&&value.length()<=1024){panel.action.accept(id,value);lastSync=0;}}}
    private static void sync(Screen screen){
        if(!previous.isEmpty() && screen instanceof InputHost host && host.webModelUnchanged())return;
        long now=System.nanoTime();
        if(!previous.isEmpty()&&now-lastSync<100_000_000L)return;
        lastSync=now;
        var model=panel(screen).model.get();
        if(model.has("hidden")){
            boolean hidden=model.get("hidden").getAsBoolean();
            if(hidden!=lastHidden){restore=true;lastHidden=hidden;}
        }
        String json=model.toString();
        if(json.equals(previous)||!view.evaluate("typeof window.updatePage").equals("function"))return;
        view.evaluate("window.updatePage("+json+")");
        nextPaint=0;
        previous=json;
        var place=browsePlaces.remove(screen);
        if(place!=null)view.evaluate("window.restoreBrowsePlace("+place+")");
    }
    public static boolean render(Screen screen,GuiGraphicsExtractor g){
        if(!active(screen))return false;
        try{
            if(screen instanceof SurfaceHost host && host.canvasOnly()){
                host.drawWebBackground(g,clientMouseX(screen),clientMouseY(screen));
                return true;
            }
            long paintStart=System.nanoTime();
            prepare(screen);
            // Reuse the last raster between browser updates. Input, resize and navigation paint immediately.
            boolean pump=restore||inputPending||heldButton>=0||paintStart>=nextPaint||lastSync==0;
            if(pump){
                inputPending=false;
                nextPaint=paintStart+3_000_000L;
                view.update();
                dispatch(screen);
                if(Minecraft.getInstance().gui.screen()!=screen)return true;
                sync(screen);
            }
            if(Minecraft.getInstance().level==null)Minecraft.getInstance().gameRenderer.panorama().extractRenderState(g,screen.width,screen.height);
            var upload=pump?view.renderPremultipliedUpload(restore,false):null;
            if(upload!=null){com.mojang.blaze3d.systems.RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,upload.x(),upload.y(),upload.width(),upload.height());restore=false;
                var boxes=JsonParser.parseString(view.evaluate("JSON.stringify({icons:JSON.parse(window.iconBoxes?window.iconBoxes():'[]'),surfaces:JSON.parse(window.surfaceBoxes?window.surfaceBoxes():'[]'),controls:JSON.parse(window.controlBoxes?window.controlBoxes():'[]')})")).getAsJsonObject();anchors=boxes.getAsJsonArray("icons");surfaces=boxes.getAsJsonArray("surfaces");controls=boxes.getAsJsonArray("controls");
            }
            if(measuring&&Boolean.getBoolean("companion.web.interactions")&&System.nanoTime()-paintStart>20_000_000L)System.out.println("UI_SLOW_FRAME update="+view.lastUpdateNanos/1e6+" raster="+view.lastRasterNanos/1e6+" transfer="+view.lastTransferNanos/1e6+" total="+(System.nanoTime()-paintStart)/1e6+" damage="+(upload==null?"none":upload.width()+"x"+upload.height()));
            if(measuring){frameSamples.add((System.nanoTime()-paintStart)/1_000_000.0);uploadedPixels+=upload==null?0:(long)upload.width()*upload.height();}

            if(screen instanceof SurfaceHost host)host.drawWebBackground(g,clientMouseX(screen),clientMouseY(screen));
            ((kiru.swing.mixin.TransitionBlitAccessor)g).companion$blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,texture.getTextureView(),com.mojang.blaze3d.systems.RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR),0,0,screen.width,screen.height,0,1,0,1,0xFFFFFFFF);
            float sx=(float)(screen.width*view.scale()/view.width()),sy=(float)(screen.height*view.scale()/view.height());
            if(screen instanceof SurfaceHost host)for(var value:surfaces){
                var box=value.getAsJsonObject();
                int x=Math.round(box.get("x").getAsFloat()*sx),y=Math.round(box.get("y").getAsFloat()*sy);
                int w=Math.round(box.get("w").getAsFloat()*sx),h=Math.round(box.get("h").getAsFloat()*sy);
                int top=box.has("clipTop")?Math.max(y,Math.round(box.get("clipTop").getAsFloat()*sy)):y;
                int bottom=box.has("clipBottom")?Math.min(y+h,Math.round(box.get("clipBottom").getAsFloat()*sy)):y+h;
                if(bottom<=top||w<=0)continue;
                g.enableScissor(x,top,x+w,bottom);
                try{host.drawWebSurface(g,box.get("id").getAsString(),x,y,w,h);}
                finally{g.disableScissor();}
            }
            for(var anchor:anchors){var box=anchor.getAsJsonObject();String id=box.has("id")?box.get("id").getAsString():"";float x=box.get("x").getAsFloat()*sx,y=box.get("y").getAsFloat()*sy,size=box.get("size").getAsFloat()*Math.min(sx,sy);if(box.has("glyph")){g.pose().pushMatrix();try{g.pose().translate(x,y);g.pose().scale(sx,sy);g.text(Minecraft.getInstance().font,box.get("glyph").getAsString(),0,0,kiru.swing.ui.UiOptions.current.text(),false);}finally{g.pose().popMatrix();}continue;}if(owner.painter!=null){owner.painter.draw(g,id,Math.round(x),Math.round(y),Math.round(size));continue;}if(Minecraft.getInstance().level==null)continue;var stack=owner.icon.apply(id);if(stack==null||stack.isEmpty())continue;g.pose().pushMatrix();try{g.pose().translate(x,y);g.pose().scale(size/16,size/16);g.item(stack,0,0);}finally{g.pose().popMatrix();}}
            return true;
        }catch(Exception|LinkageError failure){fail(failure);return false;}
    }
    private static int clientMouseX(Screen screen){var mc=Minecraft.getInstance();return (int)(mc.mouseHandler.xpos()*screen.width/mc.getWindow().getScreenWidth());}
    private static int clientMouseY(Screen screen){var mc=Minecraft.getInstance();return (int)(mc.mouseHandler.ypos()*screen.height/mc.getWindow().getScreenHeight());}
    private static void fail(Throwable failure){failed=true;System.getLogger("MineriteCompanion").log(System.Logger.Level.ERROR,"Web interface unavailable, using native menus",failure);close();}
    public static void close(){if(ownerScreen instanceof SurfaceHost host)host.closeWebSurfaces();if(texture!=null){Minecraft.getInstance().getTextureManager().release(TEXTURE);texture=null;}if(view!=null){view.close();view=null;}owner=null;ownerScreen=null;browsePlaces.clear();heldButton=-1;screenReset();previous="";anchors=new JsonArray();}
    private static void screenReset(){var screen=Minecraft.getInstance().gui.screen();if(screen!=null)screen.setDragging(false);}
    public static void removed(Screen screen){
        if(screen!=ownerScreen)return;
        if(view!=null){
            if(screen instanceof kiru.swing.hud.SettingsScreen||screen instanceof kiru.swing.modules.AppearanceScreen||screen instanceof kiru.swing.cosmetics.CosmeticCatalogScreen||screen instanceof kiru.swing.modules.HubScreen){
                try{
                    String place=view.evaluate("window.captureBrowsePlace?window.captureBrowsePlace():''");
                    if(place.startsWith("{"))browsePlaces.put(screen,JsonParser.parseString(place).getAsJsonObject());
                }catch(RuntimeException failure){
                    System.getLogger("MineriteCompanion").log(System.Logger.Level.DEBUG,"Could not remember menu position",failure);
                }
            }
            view.focus(false);
            view.evaluate("window.resetPage&&window.resetPage();if(document.body)document.body.classList.add('no-motion')");
        }
        owner=null;ownerScreen=null;previous="";anchors=new JsonArray();
    }
    public static boolean mouse(Screen screen,int type,double x,double y,int button){
        if(nativeInput||!active(screen)||view==null||owner!=panel(screen))return false;
        if(screen instanceof InputHost host&&host.webMouse(type,x,y,button))return true;
        if(type==1){heldButton=button;screen.setDragging(button==InputConstants.MOUSE_BUTTON_LEFT);}int effective=type==0?heldButton:button;
        inputPending=true;
        view.mouse(type,x*view.width()/screen.width/view.scale(),y*view.height()/screen.height/view.scale(),effective==InputConstants.MOUSE_BUTTON_LEFT?1:effective==InputConstants.MOUSE_BUTTON_RIGHT?3:effective==InputConstants.MOUSE_BUTTON_MIDDLE?2:0);
        if(type==2){heldButton=-1;screen.setDragging(false);}return true;
    }
    public static boolean wheel(Screen screen,double x,double y,double dx,double dy){
        if(nativeInput||!active(screen)||view==null||owner!=panel(screen))return false;
        if(screen instanceof InputHost host&&host.webWheel(x,y,dx,dy))return true;
        mouse(screen,0,x,y,-1);view.scroll((int)Math.clamp(dx*48,-960,960),(int)Math.clamp(dy*48,-960,960));return true;
    }
    public static boolean key(Screen screen,KeyEvent event,boolean down){if(nativeInput||!active(screen)||view==null||owner!=panel(screen))return false;inputPending=true;if(screen instanceof InputHost host&&host.webKey(event,down))return true;if(down&&event.key()==InputConstants.KEY_ESCAPE){if(!view.evaluate("window.escapePage?window.escapePage():false").equals("true"))screen.onClose();return true;}if(down&&event.hasControlDown()){if(event.key()==InputConstants.KEY_V){String text=Minecraft.getInstance().keyboardHandler.getClipboard();if(text.length()>16384)text=text.substring(0,16384);view.evaluate("window.pasteText("+new Gson().toJson(text)+")");return true;}if(event.key()==InputConstants.KEY_C||event.key()==InputConstants.KEY_X){String text=view.evaluate("window.selectedText("+(event.key()==InputConstants.KEY_X)+")");if(!text.isEmpty())Minecraft.getInstance().keyboardHandler.setClipboard(text);return true;}}int key=browserKey(event.key());int mods=event.modifiers();view.key(down?2:1,key,(event.hasShiftDown()?8:0)|(event.hasControlDown()?2:0)|(event.hasAltDown()?1:0)|((mods&InputConstants.MOD_SUPER)!=0?4:0));return true;}
    public static int browserKey(int key){int mapped=switch(key){case InputConstants.KEY_TAB->9;case InputConstants.KEY_RETURN,InputConstants.KEY_NUMPADENTER->13;case InputConstants.KEY_BACKSPACE->8;case InputConstants.KEY_DELETE->46;case InputConstants.KEY_RIGHT->39;case InputConstants.KEY_LEFT->37;case InputConstants.KEY_DOWN->40;case InputConstants.KEY_UP->38;case InputConstants.KEY_HOME->36;case InputConstants.KEY_END->35;case InputConstants.KEY_ESCAPE->27;case InputConstants.KEY_SPACE->32;case InputConstants.KEY_PAGEUP->33;case InputConstants.KEY_PAGEDOWN->34;default->-1;};if(mapped>=0)return mapped;if(key>=InputConstants.KEY_A&&key<=InputConstants.KEY_Z)return 65+key-InputConstants.KEY_A;if(key>=InputConstants.KEY_F1&&key<=InputConstants.KEY_F12)return 112+key-InputConstants.KEY_F1;int[] digits={InputConstants.KEY_0,InputConstants.KEY_1,InputConstants.KEY_2,InputConstants.KEY_3,InputConstants.KEY_4,InputConstants.KEY_5,InputConstants.KEY_6,InputConstants.KEY_7,InputConstants.KEY_8,InputConstants.KEY_9};for(int i=0;i<digits.length;i++)if(key==digits[i])return 48+i;return key;}
    public static boolean character(Screen screen,CharacterEvent event){if(nativeInput||!active(screen)||view==null||owner!=panel(screen))return false;inputPending=true;if(screen instanceof InputHost host&&host.webCharacter(event))return true;if(event.codepoint()!=10&&event.codepoint()!=13)view.character(event.codepointAsString());return true;}
    private WebUi(){}
}

