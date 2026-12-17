package fr.minerite.uilab;

import fr.minerite.companion.api.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.*;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.*;
import java.util.*;

public final class UiLabAddon implements CompanionAddon {
    private CompanionApi api;
    private UltralightView view;
    private boolean opened;
    private int ticks;
    private final List<Double> samples=new ArrayList<>();
    private Path root;
    private Menu menu;
    @Override public void initialize(CompanionApi api) {
        if(Boolean.getBoolean("companion.uilab.packSmoke")){PackSmoke.initialize();return;}
        if(Boolean.getBoolean("companion.frameBench")){FrameBench.initialize(api);return;}
        if(Boolean.getBoolean("companion.uilab.noelSmoke")){NoelSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.uilab.prismSmoke")){PrismSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.uilab.noelRedeemSmoke")){NoelRedeemSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.uilab.tntSmoke")){TntSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.vectorSmoke")){VectorSmoke.initialize(api);return;}
        if(System.getProperty("companion.uilab.review")!=null){DesignReviewSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.knifeSmoke")){KnifeSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.bpsSmoke")){BpsSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.cosmeticsSmoke")){CosmeticsSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.rpgSmoke")){RpgMenuSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.wikiBrowserSmoke")){WikiBrowserSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.automationSmoke")){AutomationSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.polishSmoke")){PolishSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.hudSmoke")){HudSmoke.initialize(api);return;}
        if(Boolean.getBoolean("companion.web.interactions")){UiInteractionSmoke.initialize(api);return;}
        if(System.getProperty("companion.web.sdk")!=null){WebSmoke.initialize(api);return;}
        this.api=api;root=Path.of(System.getProperty("companion.uilab.root"));
        var module=api.register(CompanionApi.Definition.item("preview","Interface expérimentale","Prototype local Ultralight, F10 pour ouvrir le menu","minecraft:painting",true));
        module.action("Ouvrir le prototype","Menu principal en HTML, CSS et JavaScript",()->api.client().gui.setScreen(new Menu()));
        module.key("key.keyboard.f10",()->api.client().gui.setScreen(new Menu()));
        module.onDisable(()->{if(api.client().gui.screen() instanceof Menu)api.client().gui.setScreen(new TitleScreen());});
        ClientLifecycleEvents.CLIENT_STOPPING.register(client->{if(view!=null)view.close();});
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(!module.active())return;
            if(!opened&&client.gui.overlay()==null&&client.gui.screen() instanceof TitleScreen) {
                opened=true;
                try{menu=new Menu();client.gui.setScreen(menu);}catch(Throwable failure){failure.printStackTrace();System.out.println("ULTRALIGHT_MINECRAFT_SMOKE_FAILED");if(Boolean.getBoolean("companion.uilab.smoke"))client.stop();else client.gui.setScreen(new TitleScreen());}
            }
            if(!opened||client.gui.overlay()!=null||view==null)return;
            if(!Boolean.getBoolean("companion.uilab.smoke"))return;
            try {
                ticks++;
                if(ticks==35) {
                    view.key(2,9,0);view.key(1,9,0);
                    if(!view.evaluate("document.activeElement.dataset.action").equals("multiplayer"))throw new AssertionError("Keyboard navigation");
                    view.key(2,13,0);view.key(1,13,0);
                    System.out.println("UI_LAB_ENTER_ACTION="+view.evaluate("window.pendingAction"));
                }
                if(ticks==42){if(!(client.gui.screen() instanceof JoinMultiplayerScreen)&&!client.gui.screen().getClass().getName().endsWith("CompanionServersScreen"))throw new AssertionError("Multiplayer action: "+client.gui.screen().getClass());client.gui.setScreen(menu);}
                if(ticks==44){if(menu.texture==null||menu.needsUpload)throw new AssertionError("Reopened menu texture was not restored");Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(root.resolve("build/ultralight-prototype/minecraft-keyboard-return-"+api.minecraftVersion()+".png"));}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});}
                if(ticks==48)view.evaluate("document.querySelector('[data-action=modules]').click()");
                if(ticks==54){if(!client.gui.screen().getClass().getName().equals("kiru.swing.modules.HubScreen"))throw new AssertionError("Modules action");client.gui.setScreen(menu);}
                if(ticks==60){view.evaluate("document.querySelector('[data-action=options]').click()");}
                if(ticks==66){if(!(client.gui.screen() instanceof OptionsScreen))throw new AssertionError("Options action");client.gui.setScreen(menu);}
                if(ticks==70){var coordinates=view.evaluate("(function(){var r=document.querySelector('[data-action=modules]').getBoundingClientRect();return (r.left+r.width/2)+','+(r.top+r.height/2);})()").split(",");double x=Double.parseDouble(coordinates[0]),y=Double.parseDouble(coordinates[1]);view.mouse(0,x,y,0);view.mouse(1,x,y,1);view.mouse(2,x,y,1);}
                if(ticks==76){if(!client.gui.screen().getClass().getName().equals("kiru.swing.modules.HubScreen"))throw new AssertionError("Mouse activation");client.gui.setScreen(menu);view.mouse(0,0,0,0);}
                if(ticks==80)Screenshot.takeScreenshot(client.gameRenderer.mainRenderTarget(),image->{try{image.writeToFile(root.resolve("build/ultralight-prototype/minecraft-menu-"+api.minecraftVersion()+".png"));}catch(Exception failure){throw new RuntimeException(failure);}finally{image.close();}});
                if(ticks==100){
                    var sorted=samples.stream().sorted().toList();
                    String result="ULTRALIGHT_MINECRAFT_SMOKE_PASSED "+api.minecraftVersion()+" keyboard, mouse, multiplayer, modules, options, return; frame_samples="+sorted.size()+" p50_ms="+sorted.get(sorted.size()/2)+" p95_ms="+sorted.get((int)(sorted.size()*.95));
                    System.out.println(result);Files.writeString(root.resolve("build/ultralight-prototype/metrics-"+api.minecraftVersion()+".txt"),result);client.stop();
                }
            }catch(Throwable failure){failure.printStackTrace();System.out.println("ULTRALIGHT_MINECRAFT_SMOKE_FAILED");client.stop();}
        });
    }
    private Screen nativeScreen(String name,Class<?>[] types,Object...args) {
        try{return (Screen)Class.forName(name).getConstructor(types).newInstance(args);}catch(Exception failure){throw new IllegalStateException(name,failure);}
    }
    private final class Menu extends Screen {
        private final Identifier textureId=Identifier.fromNamespaceAndPath("minerite_ui_lab","menu");
        private DynamicTexture texture;
        private int textureWidth,textureHeight;
        private long lastPaint;
        private boolean needsUpload;
        private Menu(){super(Component.literal("Minerite Companion · UI Lab"));}
        @Override protected void init() {
            int physicalWidth=minecraft.getWindow().getWidth(),physicalHeight=minecraft.getWindow().getHeight();
            if(view==null)try{
                int w=minecraft.getWindow().getWidth(),h=minecraft.getWindow().getHeight();
                String username=minecraft.getUser().getName().replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
                view=new UltralightView(Path.of(System.getProperty("companion.uilab.sdk")),w,h,Math.clamp(w/1280.0,1,2),NativeSmoke.html(root).replace("Joueur</span>",username+"</span>"));
            }catch(Exception|LinkageError failure){throw new IllegalStateException("Ultralight prototype initialization failed",failure);}
            view.resize(physicalWidth,physicalHeight,Math.clamp(physicalWidth/1280.0,1,2));
            if(texture!=null&&(textureWidth!=physicalWidth||textureHeight!=physicalHeight)){minecraft.getTextureManager().release(textureId);texture=null;}
            if(texture==null){textureWidth=view.width();textureHeight=view.height();texture=new DynamicTexture(()->"Ultralight menu prototype",new NativeImage(textureWidth,textureHeight,true));minecraft.getTextureManager().register(textureId,texture);needsUpload=true;}
        }
        @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float delta) {
            minecraft.gameRenderer.panorama().extractRenderState(g,width,height);
            if(view!=null&&System.nanoTime()-lastPaint>=16_666_667L) {
                long start=System.nanoTime();lastPaint=start;int[] pixels=view.render();
                if(pixels==null&&needsUpload)pixels=view.pixels();
                if(pixels!=null){
                    var destination=java.lang.foreign.MemorySegment.ofAddress(texture.getPixels().getPointer()).reinterpret((long)pixels.length*4);
                    for(int i=0;i<pixels.length;i++){int color=pixels[i];destination.set(java.lang.foreign.ValueLayout.JAVA_INT,(long)i*4,(color&0xFF00FF00)|((color&255)<<16)|((color>>>16)&255));}
                    texture.upload();
                    needsUpload=false;
                }
                if(ticks>20)samples.add((System.nanoTime()-start)/1_000_000.0);
            }
            g.blit(texture.getTextureView(),texture.getSampler(),0,0,width,height,0,1,0,1);
        }
        @Override public void tick(){
            if(view==null)return;String action=view.evaluate("window.takeAction?window.takeAction():''");
            if(!action.isEmpty())System.out.println("UI_LAB_NATIVE_ACTION="+action);
            switch(action){
                case "multiplayer"->minecraft.gui.setScreen(new JoinMultiplayerScreen(this));
                case "singleplayer"->minecraft.gui.setScreen(new SelectWorldScreen(this));
                case "modules"->minecraft.gui.setScreen(nativeScreen("kiru.swing.modules.HubScreen",new Class<?>[]{}));
                case "settings"->minecraft.gui.setScreen(nativeScreen("kiru.swing.ui.CompanionSettingsScreen",new Class<?>[]{Screen.class},this));
                case "wiki"->minecraft.gui.setScreen(nativeScreen("kiru.swing.wiki.WikiScreen",new Class<?>[]{Screen.class},this));
                case "appearance"->minecraft.gui.setScreen(nativeScreen("kiru.swing.front.FrontSettingsScreen",new Class<?>[]{}));
                case "options"->minecraft.gui.setScreen(api.minecraftVersion().equals("26.3")?nativeScreen("net.minecraft.client.gui.screens.options.OptionsScreen",new Class<?>[]{Screen.class,net.minecraft.client.Options.class},this,minecraft.options):nativeScreen("net.minecraft.client.gui.screens.options.OptionsScreen",new Class<?>[]{Screen.class,net.minecraft.client.Options.class,boolean.class},this,minecraft.options,false));
                case "quit"->minecraft.stop();
                default->{}
            }
        }
        private double cssX(double x){return x*view.width()/width/view.scale();}
        private double cssY(double y){return y*view.height()/height/view.scale();}
        private int button(int button){return button==0?1:button==1?3:button==2?2:0;}
        @Override public void mouseMoved(double x,double y){if(view!=null)view.mouse(0,cssX(x),cssY(y),0);}
        @Override public boolean mouseClicked(MouseButtonEvent event,boolean twice){view.mouse(1,cssX(event.x()),cssY(event.y()),button(event.button()));return true;}
        @Override public boolean mouseReleased(MouseButtonEvent event){view.mouse(2,cssX(event.x()),cssY(event.y()),button(event.button()));return true;}
        private int virtualKey(int key){return switch(key){case 258->9;case 257,335->13;case 259->8;case 261->46;case 262->39;case 263->37;case 264->40;case 265->38;default->key;};}
        private int keyModifiers(int mods){return ((mods&1)!=0?8:0)|((mods&2)!=0?2:0)|((mods&4)!=0?1:0)|((mods&8)!=0?4:0);}
        @Override public boolean keyPressed(KeyEvent event){if(event.key()==256){minecraft.gui.setScreen(new TitleScreen());return true;}view.key(2,virtualKey(event.key()),keyModifiers(event.modifiers()));return true;}
        @Override public boolean keyReleased(KeyEvent event){view.key(1,virtualKey(event.key()),keyModifiers(event.modifiers()));return true;}
        @Override public boolean charTyped(CharacterEvent event){if(event.codepoint()!=10&&event.codepoint()!=13)view.character(event.codepointAsString());return true;}
        @Override public void onClose(){minecraft.gui.setScreen(new TitleScreen());}
        @Override public void removed(){if(texture!=null){minecraft.getTextureManager().release(textureId);texture=null;}}
        @Override public boolean isPauseScreen(){return false;}
    }
}
