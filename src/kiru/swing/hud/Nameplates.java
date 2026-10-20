package kiru.swing.hud;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.phys.Vec3;
public final class Nameplates {
    private static final ThreadLocal<NameplateSettings> rendering=new ThreadLocal<>();
    public static NameplateSettings settings(){return PlayUiSettings.get().nameplates;}
    public static int background(float alpha,int original){var s=rendering.get();return s==null?net.minecraft.util.ARGB.color(alpha,original):s.backgroundColor();}
    public static void submit(EntityRenderState state,SubmitNodeCollector collector,PoseStack pose,Vec3 attachment,int y,Component text,boolean seeThrough,int light,CameraRenderState camera){
        var s=settings();
        if(!kiru.swing.modules.RemoteModules.allowed("nameplates")||!s.enabled||state.entityType!=EntityTypes.PLAYER){collector.submitNameTag(pose,attachment,y,text,seeThrough,light,camera);return;}
        if(attachment==null||!s.inRange(state.distanceToCameraSq))return;
        var previous=rendering.get();rendering.set(s);pose.pushPose();
        try{
            if(text==state.nameTag&&state.scoreText!=null)pose.translate(0,(s.scale-1)*9*1.15*.025,0);
            pose.translate(attachment.x,attachment.y+.5+s.offset,attachment.z);
            pose.scale((float)s.scale,(float)s.scale,(float)s.scale);
            pose.translate(-attachment.x,-attachment.y-.5,-attachment.z);

            collector.submitNameTag(pose,attachment,y,text,seeThrough,light,camera);
        }finally{pose.popPose();if(previous==null)rendering.remove();else rendering.set(previous);}
    }
}
