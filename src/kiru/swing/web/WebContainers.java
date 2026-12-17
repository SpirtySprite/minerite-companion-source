package kiru.swing.web;

import com.google.gson.JsonArray;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.nio.file.Path;
import kiru.swing.ui.ClientSkin;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** One transparent document beneath Minecraft's item, player and input layers.
 * Coordinates are local GUI units, including for screens with a translated pose. */
public final class WebContainers {
    private static final System.Logger LOG=System.getLogger("VectorContainers");
    private static final WebContainers MAIN=new WebContainers("containers"), RECIPES=new WebContainers("recipes");
    private final Identifier id;
    private UltralightView view;
    private DynamicTexture texture;
    private boolean failed,needsTexture=true;
    private String previous="";
    private static String html;
    private final JsonArray cards=new JsonArray();
    private int originX,originY,clipTop,clipBottom;
    private boolean collecting;
    private int pendingPaints;
    private long[] slotState=new long[64];
    private int slotCount;
    private final JsonArray slotModel=new JsonArray();
    private String previousFrame="";
    private long nextPoll;
    private String previousCards="";

    private WebContainers(String name){id=Identifier.parse("kiru:web/"+name);}

    public static int barHeight(int y,int width){
        return width<276||y<21?0:Math.min(33,y-1);
    }
    public static int tabAt(double mx,double my,int x,int y,int width){
        int bar=barHeight(y,width);
        if(bar==0||width<392||Math.abs(my-(y-bar*.5))>8.5)return -1;
        if(Math.abs(mx-(x+width-18.5))<=8.5)return 3;
        for(int i=0;i<3;i++)if(Math.abs(mx-(x+width*.5+78*(i-1)))<=36)return i;
        return -1;
    }
    private int hovered=-1;
    public static boolean recipes(GuiGraphicsExtractor g,int x,int y,int w,int h,int count){
        return RECIPES.layer(g,"recipes","RECETTES",x,y,w,h,0,UiOptions.current.accentColor(),1,null,0,0,0,0,0,count,false);
    }
    public static boolean inventory(GuiGraphicsExtractor g,int x,int y,int w,int h,int rail,int accent,float opacity,
            AbstractContainerMenu menu,int left,int top,int mx,int my,int extension,boolean browsing){
        return MAIN.layer(g,"inventory","INVENTAIRE",x,y,w,h,rail,accent,opacity,menu,left,top,mx,my,extension,browsing?1:0,extension>0);
    }
    public static boolean draw(GuiGraphicsExtractor g,String type,String title,int x,int y,int w,int h,
            int rail,int accent,float opacity,AbstractContainerMenu menu,int left,int top,int mx,int my){
        return MAIN.layer(g,type,title,x,y,w,h,rail,accent,opacity,menu,left,top,mx,my,0,0,false);
    }
    public static boolean server(GuiGraphicsExtractor g,String type,String title,int x,int y,int w,int h,int rail,int accent,boolean tabs,int mx,int my){
        return MAIN.layer(g,type,title,x,y,w,h,rail,accent,1,null,0,0,mx,my,0,0,tabs);
    }
    private boolean layer(GuiGraphicsExtractor g,String type,String title,int x,int y,int w,int h,
            int rail,int accent,float opacity,AbstractContainerMenu menu,int left,int top,int mx,int my,int extension,int count,boolean tabs){
        if(failed||!WebUi.enabled()||w<1||h<1)return false;
        try{
            var mc=Minecraft.getInstance();
            var ui=UiOptions.current;
            int scale=Math.clamp((int)Math.round(mc.getWindow().getWidth()/(double)g.guiWidth()),1,3);
            int bar=this==RECIPES?0:barHeight(y,w+extension);
            int pw=(w+extension)*scale,ph=(h+bar)*scale;
            if(view==null){
                if(html==null)html=WebUi.resource("/assets/kiru/web/containers.html")
                    .replace("{{LIBRARY_CSS}}",WebUi.resource("/assets/kiru/web/library.css"))
                    .replace("{{LIBRARY_JS}}",WebUi.resource("/assets/kiru/web/library.js"))
                    .replace("{{FONT}}",WebUi.data("/assets/kiru/font/ui.ttf"))
                    .replace("{{ART}}",WebUi.data("/assets/kiru/web/summit.png"));
                view=new UltralightView(Path.of(System.getProperty("companion.web.sdk")),pw,ph,scale,html);
            }
            boolean resize=view.width()!=pw||view.height()!=ph||view.scale()!=scale;
            if(resize){view.resize(pw,ph,scale);previous="";needsTexture=true;}
            if(previous.isEmpty()){
                view.update();
                if(!"function".equals(view.evaluate("typeof paintContainer")))return false;
            }
            // The browser only needs position, occupancy, outline colour and hover.
            // Compare those exact values before allocating JSON for a whole inventory.
            int used=0;
            boolean slotsChanged=false;
            if(menu!=null)for(var slot:menu.slots){
                if((type.equals("station")||type.equals("creative"))&&!slot.hasItem()
                        &&mc.player!=null&&slot.container!=mc.player.getInventory())continue;
                int sx=left+slot.x-x,sy=top+slot.y-y;
                if(!slot.isActive()||sx<0||sy<0||sx+16>w||sy+16>h)continue;
                int tint=slot.hasItem()?kiru.swing.modules.RarityOutlines.color(slot.getItem()):0;
                boolean hover=mx>=left+slot.x&&mx<left+slot.x+16&&my>=top+slot.y&&my<top+slot.y+16;
                // The view is bounded to 8192px per axis, so 14 bits suffice.
                long state=((long)tint<<32)|((long)sx<<18)|((long)sy<<4)|(slot.hasItem()?2:0)|(hover?1:0);
                if(used==slotState.length)slotState=java.util.Arrays.copyOf(slotState,used*2);
                if(used>=slotCount||slotState[used]!=state){
                    var cell=WebUi.object("x",sx,"y",sy,"occupied",slot.hasItem(),
                        "color",tint==0?"":ClientSkin.hex(tint),"hover",hover);
                    if(used>=slotCount)slotModel.add(cell);else slotModel.set(used,cell);
                    slotState[used]=state;
                    slotsChanged=true;
                }
                used++;
            }
            if(used<slotCount){slotModel.asList().subList(used,slotCount).clear();slotsChanged=true;}
            slotCount=used;
            var frame=WebUi.object("kind",type,"count",count,"bar",bar,"extension",extension,"tabs",tabs&&w+extension>=392,"title",title,"rail",rail,"accent",ClientSkin.hex(accent),
                "light",ui.light(),"contrast",ui.highContrast,"opacity",opacity*ui.opacity);
            String frameKey=frame.toString();
            boolean server=type.equals(type.toUpperCase(java.util.Locale.ROOT))||type.equals("directory");
            if(server){
                originX=x;originY=y;clipTop=0;clipBottom=h;
                collecting=true;
            }
            if(previous.isEmpty()||slotsChanged||!frameKey.equals(previousFrame)){
                frame.add("slots",slotModel);
                String model=frame.toString();
                previousFrame=frameKey;
                if(!"ok".equals(view.evaluate("paintContainer("+model+")")))throw new IllegalStateException("Container document rejected the model");
                previous=model;hovered=-1;pendingPaints=2;
                if(Boolean.getBoolean("companion.web.containerSmoke"))LOG.log(System.Logger.Level.INFO,"WEB_CONTAINER "+type);
            }
            int hover=tabs?tabAt(mx,my,x-extension,y,w+extension):-1;
            if(hover!=hovered){view.evaluate("hoverBar("+hover+")");hovered=hover;pendingPaints=2;}
            if(needsTexture){
                if(texture!=null)mc.getTextureManager().release(id);
                texture=new DynamicTexture(()->"Vector containers",new NativeImage(pw,ph,true));
                mc.getTextureManager().register(id,texture);
            }
            if(!server)upload();
            ((kiru.swing.mixin.TransitionBlitAccessor)g).companion$blit(RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
                texture.getTextureView(),RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                x-extension,y-bar,x+w,y+h,0,1,0,1,0xffffffff);
            return true;
        }catch(Exception|LinkageError failure){
            disable(failure);return false;
        }
    }

    private void upload(){
        // Static document: the DOM model, card list and pointer state drive changes.
        long now=System.nanoTime();
        if(!needsTexture&&pendingPaints==0&&now<nextPoll)return;
        if(pendingPaints>0)pendingPaints--;
        nextPoll=now+view.textPollNanos();
        var upload=view.renderPremultipliedUpload(needsTexture,true);
        if(upload==null)return;
        RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture.getTexture(),upload.bytes(),0,0,
            upload.x(),upload.y(),upload.width(),upload.height());
        needsTexture=false;
    }
    // Extraction queues the texture quad before the items. Complete its HTML in the
    // same extraction pass, before Minecraft submits that quad to the GPU.
    public static void clip(int top,int bottom){
        MAIN.clipTop=top-MAIN.originY;MAIN.clipBottom=bottom-MAIN.originY;
    }
    public static boolean tile(int x,int y,int w,int h,boolean selected,boolean hover){
        if(!MAIN.collecting||UiOptions.current.cardStyle!=kiru.swing.ui.SurfaceStyle.SOLID)return false;
        int localY=y-MAIN.originY;
        MAIN.cards.add(WebUi.object("x",x-MAIN.originX,"y",localY,"w",w,"h",h,
            "top",Math.max(0,MAIN.clipTop-localY),"bottom",Math.max(0,localY+h-MAIN.clipBottom),
            "selected",selected,"hover",hover));
        return true;
    }
    public static boolean catalogue(int x,int y,int w,int h,boolean selected,boolean hover,
            String label,String detail,String action,String tone){
        if(!tile(x,y,w,h,selected,hover))return false;
        var card=MAIN.cards.get(MAIN.cards.size()-1).getAsJsonObject();
        card.addProperty("label",label);
        card.addProperty("detail",detail);
        card.addProperty("action",action);
        card.addProperty("tone",tone);
        return true;
    }
    public static void finish(){
        if(!MAIN.collecting)return;
        MAIN.collecting=false;
        try{
            String next=MAIN.cards.toString();
            if(!next.equals(MAIN.previousCards)){
                if(!"ok".equals(MAIN.view.evaluate("paintCards("+next+")")))throw new IllegalStateException("Card render failed");
                MAIN.previousCards=next;MAIN.pendingPaints=2;
            }
            MAIN.upload();
        }catch(Exception|LinkageError failure){
            MAIN.failed=true;
            LOG.log(System.Logger.Level.ERROR,"Container card rendering unavailable",failure);
        }finally{MAIN.cards.asList().clear();}
    }
    private void disable(Throwable failure){
        failed=true;collecting=false;
        LOG.log(System.Logger.Level.ERROR,"Using native container controls",failure);
        release();
    }
    public static void close(){MAIN.release();RECIPES.release();html=null;}
    private void release(){
        if(texture!=null){Minecraft.getInstance().getTextureManager().release(id);texture=null;}
        if(view!=null){view.close();view=null;}
        previous="";previousCards="";needsTexture=true;
    }
}
