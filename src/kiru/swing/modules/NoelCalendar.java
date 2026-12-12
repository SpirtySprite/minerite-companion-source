package kiru.swing.modules;

import kiru.swing.hud.UiTheme;

import com.mojang.blaze3d.vertex.PoseStack;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

public final class NoelCalendar {
    public static final class Settings {
        public boolean enabled=true;
        public Map<String,Map<Integer,String>> calendars=new LinkedHashMap<>();
    }
    private static Object world;
    private static final NoelSightings sightings=new NoelSightings();
    private static int ticks,menuId=-1,noticeTicks;
    private static final NoelDiscoveries discoveries=new NoelDiscoveries();
    private static long pendingUntil;
    public static Settings settings(){
        if(ModuleSettings.data.noel==null)ModuleSettings.data.noel=new Settings();
        if(ModuleSettings.data.noel.calendars==null)ModuleSettings.data.noel.calendars=new LinkedHashMap<>();
        return ModuleSettings.data.noel;
    }
    public static boolean enabled(){return RemoteModules.allowed("noel")&&settings().enabled;}
    public static void enabled(boolean value){settings().enabled=value;sightings.clear();discoveries.clear();noticeTicks=0;ModuleSettings.save();}
    public static String calendarKey(){
        var server=Minecraft.getInstance().getCurrentServer();
        var date=LocalDate.now(ZoneId.of("Europe/Paris"));
        int year=date.getMonthValue()==1?date.getYear()-1:date.getYear();
        return (server==null?"local":server.ip.toLowerCase(Locale.ROOT))+"|"+year;
    }
    public static Map<Integer,String> codes(){
        var codes=settings().calendars.get(calendarKey());
        return codes==null?Map.of():codes;
    }
    public static void command(String command){
        String normalized=command.strip().replaceFirst("^/", "");
        if(normalized.equalsIgnoreCase("noel"))pendingUntil=System.nanoTime()+5_000_000_000L;
        else pendingUntil=0;
    }
    public static void opened(int id,String title,boolean chest){
        String normalized=ModuleCatalog.normalize(title);
        boolean named=normalized.contains("calendrier")&&(normalized.contains("avent")||normalized.contains("noel"));
        menuId=chest&&(named||System.nanoTime()<pendingUntil)?id:-1;
        pendingUntil=0;
    }
    public static void closed(){menuId=-1;}
    public static void closed(int id){if(menuId==id)closed();}
    public static boolean openFor(int id){return id>=0&&id==menuId&&enabled();}
    public static void tick(){
        var mc=Minecraft.getInstance();
        if(mc.level!=world){world=mc.level;sightings.clear();discoveries.clear();noticeTicks=0;ticks=0;closed();pendingUntil=0;}
        if(!enabled()||mc.level==null||mc.player==null){sightings.clear();discoveries.clear();noticeTicks=0;return;}
        if(noticeTicks>0)noticeTicks--;
        if(noticeTicks==0&&mc.gui.screen()==null){
            var discovery=discoveries.poll();
            if(discovery!=null){
                mc.gui.hud.setTimes(10,60,10);
                mc.gui.hud.setSubtitle(Component.literal("Code : "+discovery.code()).withStyle(style -> style.withColor(kiru.swing.ui.ClientSkin.TEXT & 0xFFFFFF)));
                mc.gui.hud.setTitle(Component.literal("Jour "+discovery.day()+" découvert !").withStyle(style -> style.withColor(UiTheme.ACCENT & 0xFFFFFF)));
                mc.gui.hud.setOverlayMessage(Component.literal("Nouveau code de Noël · Jour "+discovery.day()+" : "+discovery.code()),false);
                noticeTicks=90;
            }
        }
        if(ticks++%2!=0)return;
        var lines=new ArrayList<NoelHolograms.Line>();
        // Loaded entities include holograms behind opaque blocks; no visibility raycast is used.
        for(var entity:mc.level.entitiesForRendering()){
            if(entity instanceof Display.TextDisplay display && !display.getText().getString().isBlank()){
                var state=display.renderState();
                if(state==null)continue; // Wait for the first synchronized transform.
                var offset=state.transformation().get(1f).translation();
                var camera=mc.gameRenderer.mainCamera();
                var billboard=state.billboardConstraints();
                boolean facesCamera=billboard==Display.BillboardConstraints.CENTER;
                float yaw=facesCamera||billboard==Display.BillboardConstraints.VERTICAL?camera.yRot()-180:display.getYRot();
                float pitch=facesCamera||billboard==Display.BillboardConstraints.HORIZONTAL?-camera.xRot():display.getXRot();
                var translated=new org.joml.Vector3f(offset)
                    .rotateX((float)Math.toRadians(pitch)).rotateY((float)Math.toRadians(-yaw));
                lines.add(new NoelHolograms.Line(display.getText().getString(),entity.getX()+translated.x,
                    entity.getY()+translated.y,entity.getZ()+translated.z));
            }else if(entity.hasCustomName()){
                lines.add(new NoelHolograms.Line(entity.getCustomName().getString(),entity.getX(),entity.getY(),entity.getZ()));
            }
        }
        var scan=NoelHolograms.scan(lines);
        var detected=scan.codes();
        sightings.update(scan.headers(),detected);
        if(!detected.isEmpty()){
            var stored=settings().calendars.computeIfAbsent(calendarKey(),key->new LinkedHashMap<>());
            if(discoveries.record(stored,detected))ModuleSettings.save();
        }
    }
    public static void submit(PoseStack pose,LevelRenderState level,SubmitNodeCollector collector){
        if(!enabled()||Minecraft.getInstance().level!=world)return;
        var camera=level.cameraRenderState;
        var saved=codes();
        for(var marker:sightings.markers()){
            var found=marker.found();
            String code=found.code().isEmpty()?saved.getOrDefault(found.day(),"Code à découvrir"):found.code();
            var position=new Vec3(found.x(),found.y()+.5,found.z());
            int distance=(int)Math.sqrt(position.distanceToSqr(camera.pos));
            pose.pushPose();
            try{
                pose.translate(position.x-camera.pos.x,position.y-camera.pos.y,position.z-camera.pos.z);
                float scale=Math.clamp(distance/18f,1f,5f);
                pose.scale(scale,scale,scale);
                collector.submitNameTag(pose,Vec3.ZERO,0,
                    Component.literal("Jour "+found.day()+" : "+code+" · "+distance+" m"+(marker.remembered()?" · mémorisé":"")),true,0xF000F0,camera);
            }finally{pose.popPose();}
        }
    }
    public static void draw(GuiGraphicsExtractor g,int id,int width,int height){
        if(!openFor(id))return;
        var mc=Minecraft.getInstance();var codes=codes();
        // Scale all 24 rows together so the list stays in the upper left on small windows.
        float scale=Math.min(1f,Math.min((height-12)/272f,(width*.30f)/156f));
        scale=Math.max(.2f,scale);
        g.pose().pushMatrix();
        try{
            g.pose().translate(4,4);g.pose().scale(scale,scale);
            UiTheme.panel(g,0,0,156,272,.96f);
            UiTheme.label(g,"Calendrier de Noël",8,8,104,.92f,UiTheme.TEXT,true);
            String count=codes.size()+" / 24";
            int countWidth=mc.font.width(count);
            UiTheme.title(g,mc.font,count,148-(int)Math.ceil(countWidth*.75f),9,.75f,UiTheme.MUTED);
            UiTheme.rule(g,8,21,140);
            for(int day=1;day<=24;day++){
                String code=codes.get(day);
                int y=26+(day-1)*10;
                UiTheme.title(g,mc.font,"Jour "+day,8,y,.84f,UiTheme.MUTED);
                String value=code==null?"À découvrir":code;
                float fit=Math.min(.92f,101f/Math.max(1,mc.font.width(value)));
                g.pose().pushMatrix();
                try{
                    g.pose().translate(47,y);g.pose().scale(fit,fit);
                    g.text(mc.font,Component.literal(value),0,0,code==null?UiTheme.MUTED:UiTheme.ACCENT,false);
                }finally{g.pose().popMatrix();}
            }
        }finally{g.pose().popMatrix();}
    }
    private NoelCalendar(){}
}
