package kiru.swing.cosmetics;

import kiru.swing.modules.ModuleSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class PetSkin {
    private static String id(){
        var styles=CosmeticSettings.COMPANIONS;
        return styles.get(Math.floorMod(ModuleSettings.data.petLook,styles.size()));
    }
    public static String name(){return LocalCosmetics.label(id());}
    public static boolean ready(){return LocalCosmetics.asset(id())!=null;}
    public static void next(){
        int previous=ModuleSettings.data.petLook++;
        if(!ready())ModuleSettings.data.petLook=previous;
        ModuleSettings.save();
    }
    public static void draw(PoseStack pose,SubmitNodeCollector out,int light,float yaw){
        var asset=LocalCosmetics.asset(id());
        double time=LocalCosmetics.clock();
        var f=asset.frame("idle",time,time,true,1);
        pose.pushPose();
        try{
            pose.translate(0,.04*Math.sin(time*2.7),0);
            pose.mulPose(new org.joml.Matrix4f().rotationY((float)Math.toRadians(180-yaw)));
            pose.scale(f.scale(),f.scale(),f.scale());
            f.mesh().submit(f.pose(),pose,out,f.texture(),light,OverlayTexture.NO_OVERLAY,false);
        }finally{pose.popPose();}
    }
}
