package kiru.swing.wiki;

import com.google.gson.JsonArray;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import kiru.swing.mixin.TransitionBlitAccessor;
import kiru.swing.ui.UiOptions;
import kiru.swing.ui.UiScaling;
import kiru.swing.web.UltralightView;
import kiru.swing.web.WebUi;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.nio.file.Path;

public final class WikiBrowserScreen extends Screen implements WebUi.SurfaceHost, WebUi.InputHost {
    private static final Identifier TEXTURE=Identifier.fromNamespaceAndPath("minerite_companion","live_wiki");
    private final Screen parent;
    private UltralightView website;
    private DynamicTexture texture;
    private String address=WikiWebsite.HOME,title="Minerite Community",error="",outside="";
    private int x,y,w,h,held=-1;
    private double zoom=1;
    private boolean focus,restore=true;
    private long opened,poll;

    public static void open(Screen parent){
        Minecraft.getInstance().gui.setScreen(WebUi.enabled()?new WikiBrowserScreen(parent):new WikiScreen(parent));
    }

    public WikiBrowserScreen(Screen parent){super(Component.literal("Wiki Minerite Community"));this.parent=parent;}

    @Override protected void init(){
        addRenderableWidget(new kiru.swing.stats.StatsScreen.FlatButton(12,height-30,80,"Retour",this::onClose));
        addRenderableWidget(new kiru.swing.stats.StatsScreen.FlatButton(100,height-30,100,"Wiki hors ligne",()->minecraft.gui.setScreen(new WikiScreen(parent))));
        WebUi.attach(this,this::model,this::action);
    }

    private com.google.gson.JsonObject model(){
        var model=WebUi.page("website",title,"Minerite Community · Site communautaire indépendant");
        model.addProperty("url",address);model.addProperty("loading",website==null||website.loading());
        model.addProperty("error",error);model.addProperty("outside",outside);model.addProperty("zoom",Math.round(zoom*100));
        var actions=new JsonArray();
        actions.add(WebUi.object("id","previous","label","Précédent","disabled",website==null||!website.canGoBack()));
        actions.add(WebUi.object("id","next","label","Suivant","disabled",website==null||!website.canGoForward()));
        actions.add(WebUi.object("id","reload","label","Actualiser"));
        actions.add(WebUi.object("id","home","label","Accueil du wiki"));
        model.add("actions",actions);return model;
    }

    private void action(String id,String value){
        switch(id){
            case "previous"->{if(website!=null)website.goBack();}
            case "next"->{if(website!=null)website.goForward();}
            case "reload"->{error="";outside="";if(website!=null){website.loadUrl(address);opened=System.nanoTime();}}
            case "home"->{address=WikiWebsite.HOME;error="";outside="";if(website!=null){website.loadUrl(address);opened=System.nanoTime();}}
            case "smaller"->zoom=Math.max(.65,zoom-.1);
            case "larger"->zoom=Math.min(2,zoom+.1);
            case "offline"->minecraft.gui.setScreen(new WikiScreen(parent));
            case "external"->{String link=outside.isEmpty()?address:outside;if(WikiWebsite.external(link))kiru.swing.compat.MinecraftAccess.confirmLink(this,link);}
            case "back"->onClose();
            default->{}
        }
    }

    @Override public void drawWebSurface(GuiGraphicsExtractor g,String id,int x,int y,int width,int height){
        if(!id.equals("website"))return;
        this.x=x;this.y=y;w=width;h=height;
        if(w<1||h<1||!error.isEmpty()||!outside.isEmpty())return;
        try{
            double ratio=minecraft.getWindow().getWidth()/(double)this.width;
            int pixelsW=Math.clamp((int)Math.round(w*ratio),1,4096),pixelsH=Math.clamp((int)Math.round(h*ratio),1,4096);
            double scale=UiScaling.menu(minecraft.getWindow().getWidth(),this.width,UiOptions.current)*zoom;
            var raster=UiScaling.raster(pixelsW,pixelsH,scale);
            pixelsW=raster.width();pixelsH=raster.height();scale=raster.scale();
            if(website==null){website=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),pixelsW,pixelsH,scale,"",true);website.loadUrl(address);opened=System.nanoTime();}
            boolean resized=website.width()!=pixelsW||website.height()!=pixelsH;
            website.resize(pixelsW,pixelsH,scale);
            if(texture==null||resized){if(texture!=null)minecraft.getTextureManager().release(TEXTURE);texture=new DynamicTexture(()->"Minerite Community website",new NativeImage(pixelsW,pixelsH,true));minecraft.getTextureManager().register(TEXTURE,texture);restore=true;}
            var upload=website.renderPremultipliedUpload(restore,true);
            if(upload!=null){RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,upload.x(),upload.y(),upload.width(),upload.height());restore=false;}
            ((TransitionBlitAccessor)g).companion$blit(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,texture.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(com.mojang.blaze3d.textures.FilterMode.LINEAR),x,y,x+w,y+h,0,1,0,1,0xFFFFFFFF);
            if(System.nanoTime()-poll>250_000_000L){
                poll=System.nanoTime();String next=website.url();
                if(!next.isEmpty()&&!next.equals("about:blank")){
                    if(!WikiWebsite.allowed(next)){website.stopLoading();if(WikiWebsite.external(next))outside=next;else error="Ce type de lien n’est pas pris en charge.";return;}
                    address=next;
                }
                String current=website.title();if(!current.isBlank())title=current.length()>160?current.substring(0,160):current;
                if(website.loading()&&System.nanoTime()-opened>30_000_000_000L){website.stopLoading();error="Le site ne répond pas. Réessayez ou consultez le wiki hors ligne.";}
            }
        }catch(RuntimeException|LinkageError failure){error="Le navigateur intégré est indisponible. Le wiki hors ligne reste accessible.";System.getLogger("MineriteCompanion").log(System.Logger.Level.WARNING,"Live wiki unavailable",failure);releaseWebsite();}
    }

    private boolean inside(double mx,double my){return mx>=x&&my>=y&&mx<x+w&&my<y+h;}
    private int browserButton(int button){return button==0?1:button==1?3:button==2?2:0;}
    @Override public boolean webMouse(int type,double mx,double my,int button){
        if(website==null||!error.isEmpty()||!outside.isEmpty())return false;
        boolean inside=inside(mx,my);
        if(type==1){focus=inside;website.focus(focus);if(inside){held=button;setDragging(button==InputConstants.MOUSE_BUTTON_LEFT);}}
        if(!inside&&held<0)return false;
        int effective=type==0?held:button;
        website.mouse(type,(mx-x)*website.width()/w/website.scale(),(my-y)*website.height()/h/website.scale(),browserButton(effective));
        if(type==2){held=-1;setDragging(false);}
        return true;
    }
    @Override public boolean webWheel(double mx,double my,double dx,double dy){
        if(website==null||!inside(mx,my)||!error.isEmpty()||!outside.isEmpty())return false;
        website.mouse(0,(mx-x)*website.width()/w/website.scale(),(my-y)*website.height()/h/website.scale(),0);
        website.scroll((int)Math.clamp(dx*48,-960,960),(int)Math.clamp(dy*48,-960,960));return true;
    }
    @Override public boolean webKey(KeyEvent event,boolean down){
        if(!focus||website==null||event.key()==InputConstants.KEY_ESCAPE)return false;
        if(down&&event.hasControlDown()&&event.key()==InputConstants.KEY_V){String value=minecraft.keyboardHandler.getClipboard();website.character(value.substring(0,Math.min(value.length(),16384)));return true;}
        if(down&&event.hasControlDown()&&event.key()==InputConstants.KEY_C){minecraft.keyboardHandler.setClipboard(website.evaluate("String(window.getSelection()).slice(0,16384)"));return true;}
        int modifiers=(event.hasShiftDown()?8:0)|(event.hasControlDown()?2:0)|(event.hasAltDown()?1:0)|((event.modifiers()&InputConstants.MOD_SUPER)!=0?4:0);
        website.key(down?2:1,WebUi.browserKey(event.key()),modifiers);return true;
    }
    @Override public boolean webCharacter(CharacterEvent event){if(!focus||website==null)return false;if(event.codepoint()!=10&&event.codepoint()!=13)website.character(event.codepointAsString());return true;}
    @Override public boolean keyPressed(KeyEvent event){return WebUi.key(this,event,true)||super.keyPressed(event);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float dt){
        if(WebUi.render(this,g))return;
        kiru.swing.hud.UiTheme.screen(g,6,6,width-12,height-12);kiru.swing.hud.UiTheme.label(g,"Le wiki en ligne nécessite le navigateur intégré.",16,18,width-32,1,kiru.swing.hud.UiTheme.TEXT,true);super.extractRenderState(g,mx,my,dt);
    }
    private void releaseWebsite(){if(texture!=null){minecraft.getTextureManager().release(TEXTURE);texture=null;}if(website!=null){website.close();website=null;}held=-1;focus=false;}
    @Override public void closeWebSurfaces(){releaseWebsite();}
    @Override public void removed(){releaseWebsite();super.removed();}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public boolean isPauseScreen(){return false;}
}
