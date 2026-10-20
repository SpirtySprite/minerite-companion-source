package kiru.swing.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

public final class PickaxeTransforms {
    public static void apply(PoseStack poses,PickaxePose p){
        poses.translate(p.x(),p.y(),p.z());
        poses.mulPose(Axis.XP.rotationDegrees((float)p.pitch()));
        poses.mulPose(Axis.YP.rotationDegrees((float)p.yaw()));
        poses.mulPose(Axis.ZP.rotationDegrees((float)p.roll()));
        poses.scale((float)p.scaleX(),(float)p.scaleY(),(float)p.scaleZ());
    }
}
