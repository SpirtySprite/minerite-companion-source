package kiru.swing.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.FilterMode;
import kiru.swing.mixin.TransitionBlitAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import java.util.ArrayList;
import java.util.List;


public final class MenuTransitions {
    private record Bounds(int x,int y,int width,int height){}
    private record Snapshot(GpuTexture texture,GpuTextureView view,int width,int height,Bounds area) {
        void close(){try{view.close();}finally{texture.close();}}
    }
    private static final List<Snapshot> retired=new ArrayList<>();
    private static Screen logical,presented,extracting;
    private static Bounds bounds,presentedBounds;
    private static boolean hasPresented,presentedOverlay,drawnOverlay,failed;
    private static Snapshot image,spare;
    private static Screen destination;
    private static long since;
    private static int duration,guiWidth,guiHeight;
    private static boolean closing,opening,veil;
    private static UiOptions.Motion style;
    private MenuTransitions(){}
    private static boolean enabled(){return UiOptions.current.animations&&UiOptions.current.menuAnimations&&!failed;}
    private static boolean eligible(Screen screen){
        if(screen==null)return false;
        if(screen instanceof kiru.swing.hud.HudEditor)return false;
        if(screen.getClass().getName().startsWith("kiru.swing."))return true;
        if((screen instanceof TitleScreen||screen instanceof PauseScreen)&&kiru.swing.front.FrontSettings.get().enabled)return true;
        if(kiru.swing.menus.WorkstationSkin.supported(screen)&&kiru.swing.hud.PlayUiSettings.get().inventory)return true;
        return screen instanceof kiru.swing.menus.StyledMenuAccess access&&access.kiru$styledActive();
    }
    public static void beginScreen(Screen screen,int width,int height){
        extracting=screen;bounds=new Bounds(0,0,width,height);
    }
    public static boolean enter(GuiGraphicsExtractor g,Screen screen){
        if(!enabled()||closing||destination!=screen||(image==null&&!veil)||style==UiOptions.Motion.FADE)return false;
        double progress=since==0?0:progress();
        if(progress>=1)return false;
        float left=(float)(1-MotionCurve.blend(progress));
        g.pose().pushMatrix();
        if(style==UiOptions.Motion.GLIDE)g.pose().translate(0,left*(opening?6:3));
        else{float scale=1-left*.012f;g.pose().translate(g.guiWidth()/2f,g.guiHeight()/2f);g.pose().scale(scale,scale);g.pose().translate(-g.guiWidth()/2f,-g.guiHeight()/2f);}
        return true;
    }
    private static double progress(){
        long now=System.nanoTime();
        if(since==0)since=now;
        return Math.clamp((now-since)/(Math.max(1,duration)*1_000_000.0),0,1);
    }
    public static void bounds(int x,int y,int width,int height){
        if(extracting!=null)bounds=new Bounds(x-5,y-3,width+10,height+11);
    }
    public static void changed(Screen next){
        Screen old=logical;logical=next;
        if(old==next)return;
        boolean canCapture=hasPresented&&(presented==old||presentedOverlay||image!=null||veil);
        cancel();
        if(kiru.swing.menus.AuctionBrowser.backgroundTransition(old,next))return;
        if(!enabled()||Minecraft.getInstance().gui.overlay()!=null)return;
        if(next!=null&&!eligible(next)||next==null&&!eligible(old))return;
        closing=next==null;opening=old==null;destination=next;
        duration=closing?UiOptions.current.closeMillis:opening?UiOptions.current.openMillis:UiOptions.current.switchMillis;
        style=UiOptions.current.motion;

        boolean liveChange=next!=null&&(old instanceof AbstractContainerScreen<?>||next instanceof AbstractContainerScreen<?>)&&!opening;
        if(canCapture&&!liveChange)capture(opening||presentedOverlay?null:presentedBounds);
        else if(next!=null)veil=true;
        since=0;
    }
    public static void contentChanged(Screen owner){
        if(owner==null||owner!=Minecraft.getInstance().gui.screen()||!enabled()||kiru.swing.web.WebUi.active(owner))return;
        if(destination==owner&&(image!=null||veil)&&(since==0||System.nanoTime()-since<5_000_000L))return;
        boolean canCapture=hasPresented&&presented==owner;
        cancel();destination=owner;closing=opening=false;
        duration=UiOptions.current.switchMillis;style=UiOptions.current.motion;
        if(canCapture&&!(owner instanceof AbstractContainerScreen<?>))capture(presentedOverlay?null:presentedBounds);else veil=true;
        since=0;
    }
    private static void capture(Bounds area){
        GpuTexture texture=null;GpuTextureView view=null;
        try{
            var mc=Minecraft.getInstance();var device=RenderSystem.tryGetDevice();
            var source=mc.gameRenderer.mainRenderTarget().getColorTexture();
            if(device==null||source==null||source.isClosed()||(source.usage()&GpuTexture.USAGE_COPY_SRC)==0){veil=destination!=null;return;}
            int width=source.getWidth(0),height=source.getHeight(0);
            guiWidth=mc.getWindow().getGuiScaledWidth();guiHeight=mc.getWindow().getGuiScaledHeight();
            if(width<=0||height<=0||guiWidth<=0||guiHeight<=0)return;
            if(spare!=null){
                if(spare.width==width&&spare.height==height&&spare.texture.getFormat()==source.getFormat()){
                    texture=spare.texture;view=spare.view;
                }else spare.close();
                spare=null;
            }
            if(texture==null){
                texture=device.createTexture("Vector menu transition",GpuTexture.USAGE_COPY_DST|GpuTexture.USAGE_TEXTURE_BINDING,source.getFormat(),width,height,1,1);
                view=device.createTextureView(texture);
            }
            device.createCommandEncoder().copyTextureToTexture(source,texture,0,0,0,0,0,width,height);
            Bounds crop=area==null?new Bounds(0,0,guiWidth,guiHeight):clip(area,guiWidth,guiHeight);
            image=new Snapshot(texture,view,width,height,crop);
        }catch(RuntimeException|LinkageError failure){
            if(view!=null)view.close();if(texture!=null)texture.close();
            failed=true;
            org.slf4j.LoggerFactory.getLogger("MineriteCompanion").warn("Menu transitions disabled for this graphics session",failure);
        }
    }
    private static Bounds clip(Bounds b,int width,int height){int x=Math.clamp(b.x,0,width),y=Math.clamp(b.y,0,height);return new Bounds(x,y,Math.clamp(b.x+b.width,0,width)-x,Math.clamp(b.y+b.height,0,height)-y);}
    public static void overlay(GuiGraphicsExtractor g){
        var mc=Minecraft.getInstance();
        drawnOverlay=false;
        if(!enabled()||mc.gui.overlay()!=null||mc.gui.screen()!=destination){cancel();return;}
        if(image==null&&!veil)return;
        double progress=progress();
        if(progress>=1){cancel();return;}
        float left=(float)(1-MotionCurve.blend(progress));
        g.nextStratum();
        if(image==null){
            if(veil){Bounds b=bounds==null?new Bounds(0,0,g.guiWidth(),g.guiHeight()):clip(bounds,g.guiWidth(),g.guiHeight());
                g.fill(b.x,b.y,b.x+b.width,b.y+b.height,((int)(left*28)<<24)|(UiOptions.current.light()?0xFFFFFF:0x101216));drawnOverlay=true;}
            return;
        }
        if(g.guiWidth()!=guiWidth||g.guiHeight()!=guiHeight||mc.gameRenderer.mainRenderTarget().width!=image.width||mc.gameRenderer.mainRenderTarget().height!=image.height){cancel();return;}
        Bounds b=image.area;
        try{
            g.pose().pushMatrix();
            try{
                if(!opening&&style!=UiOptions.Motion.FADE){
                    float amount=1-left;
                    if(style==UiOptions.Motion.GLIDE)g.pose().translate(0,amount*(closing?9:-6));
                    else{float scale=1-amount*.025f;g.pose().translate(b.x+b.width/2f,b.y+b.height/2f);g.pose().scale(scale,scale);g.pose().translate(-b.x-b.width/2f,-b.y-b.height/2f);}
                }
                ((TransitionBlitAccessor)g).companion$blit(RenderPipelines.GUI_TEXTURED,image.view,RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                    b.x,b.y,b.x+b.width,b.y+b.height,b.x/(float)guiWidth,(b.x+b.width)/(float)guiWidth,1-b.y/(float)guiHeight,1-(b.y+b.height)/(float)guiHeight,((int)(left*255)<<24)|0xFFFFFF);
                drawnOverlay=true;
            }finally{g.pose().popMatrix();}
        }catch(RuntimeException|LinkageError failure){failed=true;cancel();org.slf4j.LoggerFactory.getLogger("MineriteCompanion").warn("Menu transition rendering disabled",failure);}
    }
    public static void presented(){

        for(var old:retired){
            if(spare!=null)spare.close();
            spare=old;
        }
        retired.clear();
        var mc=Minecraft.getInstance();
        presented=extracting;presentedBounds=bounds;hasPresented=true;presentedOverlay=drawnOverlay;
        if(mc.gui.screen()==null){presented=null;presentedBounds=null;}
        extracting=null;bounds=null;drawnOverlay=false;
    }
    public static void shutdown(){
        cancel();
        for(var old:retired)old.close();
        retired.clear();
        if(spare!=null){spare.close();spare=null;}
    }
    public static void navigationButton(String label){
        if(UiOptions.current.smoothScrolling)return;
        if(java.util.Set.of("<",">","‹","›","< Group","Group >").contains(label))contentChanged(Minecraft.getInstance().gui.screen());
    }
    private static void cancel(){if(image!=null){retired.add(image);image=null;}veil=false;destination=null;}
}
