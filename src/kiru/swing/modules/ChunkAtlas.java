package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import java.util.*;

public final class ChunkAtlas {
    static final RadarBook radar=new RadarBook();
    static KeyMapping open,borders;
    private static final AtlasTerrain terrain=new AtlasTerrain();
    private static boolean surface;
    private static final AtlasOverview overview=new AtlasOverview();
    private static AtlasArchive archive;
    private static boolean ignoreSavedReports;
    static AtlasOverview.Area explored(){return overview.area(ModuleSettings.data.atlasSurface);}
    static int savedCount(){return overview.count();}
    static boolean storageFailed(){return archive!=null && archive.failed;}
    static void clearRadar(){
        radar.clear();ignoreSavedReports=true;
        if(archive!=null)archive.saveReport(null);
    }
    private static int idle;
    static BlockPos pin;
    static boolean labels=true;
    private static final int EMPTY=0xff121c26;
    private static java.lang.ref.WeakReference<Object> level=new java.lang.ref.WeakReference<>(null);
    private static boolean reset=true;
    static KeyMapping key(String id,int code,KeyMapping.Category cat){
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.vector."+id,code,cat));
    }
    static void init(KeyMapping.Category cat){
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(client->AtlasArchive.flush());
        open=key("atlas",InputConstants.KEY_K,cat);
        borders=key("borders",InputConstants.KEY_G,cat);
    }
    static boolean visible(){return ModuleSettings.data.atlas && RemoteModules.allowed("atlas");}
    static void toggle(){ModuleSettings.data.atlas=!ModuleSettings.data.atlas;ModuleSettings.save();}
    static boolean lines(){return Minecraft.getInstance().debugEntries.isCurrentlyEnabled(DebugScreenEntries.CHUNK_BORDERS);}
    static void toggleLines(){
        var mc=Minecraft.getInstance();
        if(!RemoteModules.allowed("borders"))return;
        boolean on=mc.debugEntries.toggleStatus(DebugScreenEntries.CHUNK_BORDERS);
        if(mc.player!=null)mc.player.sendOverlayMessage(Component.literal("Bordures de chunks · "+(on?"Activées":"Désactivées")));
    }
    static void show(){
        var mc=Minecraft.getInstance();
        if(mc.player!=null && mc.level!=null && RemoteModules.allowed("atlas"))mc.gui.setScreen(new AtlasScreen());
    }
    private static void world(Minecraft mc){
        long now=System.currentTimeMillis();
        boolean changed=level.get()!=mc.level || mc.level==null && archive!=null;
        if(changed || archive!=null && now>=archive.expires){
            level=new java.lang.ref.WeakReference<>(mc.level);
            if(archive!=null)archive.close();
            archive=null;
            radar.onScan=null;radar.clear();reset=true;pin=null;
            if(changed)PetStudio.reset();
            overview.clear(mc);terrain.release(mc);
        }
        if(archive==null && mc.level!=null && mc.player!=null){
            var server=mc.getCurrentServer();
            String world=server!=null?"remote:"+server.ip.toLowerCase(Locale.ROOT):
                mc.getSingleplayerServer()==null?null:"local:"+mc.getSingleplayerServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toAbsolutePath().normalize();
            if(world==null)return;
            String scope=mc.player.getUUID()+"|"+world+"|"+mc.level.dimension();
            archive=new AtlasArchive(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("vector-atlas-v1"),scope,java.time.Instant.ofEpochMilli(now));
            radar.onScan=archive::saveReport;
            ignoreSavedReports=false;
        }
    }
    public static void message(Component component,String s){
        var mc=Minecraft.getInstance();
        if(mc.level==null || !RemoteModules.allowed("atlas"))return;
        world(mc);
        if(!s.contains("[Radar]")&&!s.contains("▸"))return;
        long time=System.currentTimeMillis();
        if(s.indexOf('\n')<0){radar.receive(s,time,component);return;}
        var current=new net.minecraft.network.chat.MutableComponent[]{Component.empty()};
        component.visit((style,text)->{
            int from=0;
            for(int i=0;i<text.length();i++)if(text.charAt(i)=='\n'){
                if(i>from)current[0].append(Component.literal(text.substring(from,i)).withStyle(style));
                radar.receive(current[0].getString(),time,current[0]);
                current[0]=Component.empty();
                from=i+1;
            }
            if(from<text.length())current[0].append(Component.literal(text.substring(from)).withStyle(style));
            return Optional.empty();
        },net.minecraft.network.chat.Style.EMPTY);
        radar.receive(current[0].getString(),time,current[0]);
    }
    static void tick(){
        var mc=Minecraft.getInstance();
        world(mc);
        while(borders.consumeClick())if(mc.gui.screen()==null && mc.player!=null)toggleLines();
        while(open.consumeClick())if(mc.gui.screen()==null)show();
        if(mc.player==null || mc.level==null)return;
        if(archive!=null){
            for(var scan=archive.reports.poll();scan!=null;scan=archive.reports.poll())if(!ignoreSavedReports)radar.restore(scan);
            overview.drain(archive);
        }
        var screen=mc.gui.screen() instanceof AtlasScreen map?map:null;
        if(screen==null && !visible()){if(++idle==200){terrain.release(mc);overview.release(mc);}reset=true;return;}
        idle=0;
        var p=mc.player;
        int px=screen==null?p.getBlockX():screen.centerX(),pz=screen==null?p.getBlockZ():screen.centerZ();
        surface=ModuleSettings.data.atlasSurface;
        int range=screen==null?Math.clamp(ModuleSettings.data.atlasRange,16,128):screen.span;
        if(screen!=null)overview.prepare(mc,px,pz,range,surface);
        terrain.tick(mc,px,pz,p.getBlockY(),range,screen!=null,surface,archive);
        reset=false;
    }

    public static void hud(GuiGraphicsExtractor g){
        if(!visible()||reset)return;
        var cfg=ModuleSettings.data;
        int size=Math.min(Math.clamp(cfg.atlasSize,72,220),Math.min(g.guiWidth()/2,g.guiHeight()/2));
        int x=9+(g.guiWidth()-size-18)*Math.clamp(cfg.atlasX,0,100)/100;
        int t=9+(g.guiHeight()-size-35)*Math.clamp(cfg.atlasY,0,100)/100;
        var mc=Minecraft.getInstance();
        var p=mc.player;
        var point=p.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        g.fill(x-5,t-5,x+size+5,t+size+20,0x99050910);
        g.fill(x-4,t-4,x+size+4,t+size+18,0xf20c121b);
        g.outline(x-3,t-3,size+6,size+20,0xff455568);
        for(int i=1;i<8;i++){
            int u=i*size/8;
            g.fill(x+u,t-3,x+u+1,t,0xffb7ccdc);
            g.fill(x-3,t+u,x,t+u+1,0xffb7ccdc);
            g.fill(x+size,t+u,x+size+3,t+u+1,0xffb7ccdc);
        }
        draw(g,new MapView(x,t,size,size,point.x,point.z,Math.clamp(cfg.atlasRange,16,128)),false);
        var font=Minecraft.getInstance().font;
        String coords=p.getBlockX()+"  "+p.getBlockY()+"  "+p.getBlockZ();
        g.fill(x,t+size,x+size,t+size+1,0xff546b76);
        float scale=Math.min(1f,(float)size/font.width(coords));
        g.pose().pushMatrix();g.pose().translate(x+size/2f,t+size+5);g.pose().scale(scale,scale);
        g.centeredText(font,coords,0,0,0xffedf4f6);g.pose().popMatrix();
    }
    static void draw(GuiGraphicsExtractor g,MapView v,boolean big){
        var mc=Minecraft.getInstance();
        int x=v.x(),t=v.y(),r=x+v.width(),b=t+v.height();
        g.fill(x,t,r,b,EMPTY);
        if(reset || mc.player==null)return;
        g.enableScissor(x,t,r,b);
        if(big)overview.draw(g,v,surface);
        if(v.span()<=224)terrain.draw(g,v);
        int firstX=v.chunkX(x),lastX=v.chunkX(r),firstZ=v.chunkZ(t),lastZ=v.chunkZ(b);
        if(ModuleSettings.data.atlasGrid && v.scale()*16>=9){
            for(int i=firstX;i<=lastX;i++){
                int a=v.sx(i*16);
                g.fill(a,t,a+1,b,0x51000000);
            }
            for(int i=firstZ;i<=lastZ;i++){
                int a=v.sz(i*16);
                g.fill(x,a,r,a+1,0x51000000);
            }
        }
        var p=mc.player;
        int px=v.sx(big?p.getX():v.cx()),pz=v.sz(big?p.getZ():v.cz());
        if(labels)for(var scan:radar.all()){
            int i=scan.x(),j=scan.z();
            if(i<firstX||i>lastX||j<firstZ||j>lastZ)continue;
            int left=v.sx(i*16),top=v.sz(j*16),right=v.sx(i*16+16),bottom=v.sz(j*16+16);
            int color=scan.items().isEmpty()?0xffa7bec7:scan.items().getFirst().color();
            if(right-left<6){g.fill(left,top,Math.max(left+2,right),Math.max(top+2,bottom),color);continue;}
            g.fill(left,top,right,bottom,0x36000000|(color&0xffffff));
            g.outline(left,top,right-left,bottom-top,color);
            int l=Math.max(left,x),u=Math.max(top,t),w=Math.min(right,r)-l,h=Math.min(bottom,b)-u;
            if(w<12 || h<8)continue;
            label(g,scan,l,u,w,h,px,pz,big);
        }
        if(pin!=null){
            double dx=v.sx(pin.getX()+.5)-(x+r)*.5,dz=v.sz(pin.getZ()+.5)-(t+b)*.5;
            double fit=Math.max(1,Math.max(Math.abs(dx)/(v.width()*.5-12),Math.abs(dz)/(v.height()*.5-12)));
            int ax=(x+r)/2+(int)Math.round(dx/fit),az=(t+b)/2+(int)Math.round(dz/fit);
            g.pose().pushMatrix();g.pose().translate(ax,az);g.pose().rotate((float)Math.PI/4);
            g.fill(-5,-5,5,5,0xff251b12);g.fill(-4,-4,4,4,0xffffbd53);g.fill(-2,-2,2,2,0xff38281c);
            g.pose().popMatrix();
            if(big && fit==1)g.centeredText(mc.font,Math.round(Math.hypot(pin.getX()+.5-p.getX(),pin.getZ()+.5-p.getZ()))+" m",ax,az-17,0xffffd088);
        }
        g.pose().pushMatrix();
        g.pose().translate(px,pz);
        g.pose().rotate((float)Math.toRadians(p.getYRot()+180));
        for(int i=0;i<2;i++){
            int margin=1-i;
            for(int row=0;row<10;row++){
                int half=(row*5)/10;
                g.fill(-half-margin,row-6-margin,half+margin+1,row-5+margin,i==0?0xff152027:0xfff3fffd);
            }
        }
        g.fill(-1,-1,2,4,0xff32daae);
        g.pose().popMatrix();
        g.disableScissor();
        compass(g,"N",(x+r)/2,t+6);
        compass(g,"S",(x+r)/2,b-6);
        compass(g,"O",x+6,(t+b)/2);
        compass(g,"E",r-6,(t+b)/2);
    }
    private static void compass(GuiGraphicsExtractor g,String label,int x,int y){
        g.fill(x-5,y-5,x+6,y+5,0xc80b1019);
        g.centeredText(Minecraft.getInstance().font,label,x,y-4,label.equals("N")?0xffff8066:0xfff7faff);
    }
    static void label(GuiGraphicsExtractor g,RadarBook.Scan scan,int x,int y,int w,int h,int px,int pz,boolean big){
        var font=Minecraft.getInstance().font;
        boolean header=scan.items().isEmpty() || big && w>=font.width(scan.header())*.73f;
        int width=header?font.width(scan.header()):1;
        for(var f:scan.items())width=Math.max(width,f.styled()==null?font.width(f.raw()):font.width(f.styled()));
        int rows=scan.items().size()+(header?1:0);
        float scale=Math.min(big?1.15f:.85f,Math.min((w-6f)/width,(h-4f)/(rows*11)));
        int bw=(int)Math.ceil(width*scale),bh=(int)Math.ceil(rows*11*scale);
        int left=x+(w-bw)/2,top=y+(h-bh)/2;
        if(px>=x && px<x+w && pz>=y && pz<y+h){
            int above=pz-y,below=y+h-pz;
            if(Math.max(above,below)>bh+10)top=above>=below?y+4:y+h-bh-4;
        }
        g.fill(left-2,top-1,left+bw+2,top+bh+1,0xe8091018);
        if(!scan.items().isEmpty())g.fill(left-2,top-1,left-1,top+bh+1,scan.items().getFirst().color());
        g.pose().pushMatrix();
        g.pose().translate(left,top);
        g.pose().scale(scale,scale);
        int row=1;
        if(header){g.text(font,scan.header(),0,row,0xff85f97e,true);row+=11;}
        for(var f:scan.items()){
            if(f.styled()!=null)g.text(font,f.styled(),0,row,0xffffffff,true);
            else g.text(font,f.raw(),0,row,f.color(),true);
            row+=11;
        }
        g.pose().popMatrix();
    }
    static boolean surface(){return surface;}
}
