package kiru.swing.cosmetics;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public final class CosmeticLayer extends RenderLayer<AvatarRenderState,PlayerModel> {
    public CosmeticLayer(RenderLayerParent<AvatarRenderState,PlayerModel> parent){super(parent);}
    @Override public void submit(PoseStack poses,SubmitNodeCollector collector,int light,AvatarRenderState state,float yaw,float pitch){
        var fitting = CatalogFittingRoom.frames(state);
        if (fitting != null) {
            for (var sample : fitting) draw(sample, poses, collector, light);
            return;
        }
        if(!LocalCosmetics.applies(state))return;
        double time=LocalCosmetics.clock();
        draw(LocalCosmetics.wings(time,state.fallFlyingTimeInTicks>0),poses,collector,light);
        boolean walking = state.walkAnimationSpeed > .05f;
        draw(LocalCosmetics.waist(time, walking), poses, collector, light);
        draw(LocalCosmetics.pet(time),poses,collector,light);
        for (var slot : CosmeticSettings.Slot.values()) {
            draw(LocalCosmetics.accessory(slot, time, walking), poses, collector, light);
        }
    }
    private void draw(LocalCosmetics.Frame frame,PoseStack poses,SubmitNodeCollector collector,int light){
        if(frame==null)return;
        var model = getParentModel();
        switch (frame.anchor()) {
            case BODY -> atPart(frame, model.body, false, poses, collector, light);
            case HEAD -> atPart(frame, model.head, false, poses, collector, light);
            case RIGHT_ARM -> {
                atPart(frame, model.rightArm, false, poses, collector, light);
                atPart(frame, model.leftArm, true, poses, collector, light);
            }
            case RIGHT_LEG -> {
                atPart(frame, model.rightLeg, false, poses, collector, light);
                atPart(frame, model.leftLeg, true, poses, collector, light);
            }
        }
    }

    private void atPart(LocalCosmetics.Frame frame, ModelPart part, boolean mirror, PoseStack poses,
                        SubmitNodeCollector collector, int light) {
        if (!part.visible) return;
        poses.pushPose();
        try{
            part.translateAndRotate(poses);
            if (mirror) poses.scale(-1, 1, 1);
            poses.translate(frame.x()/16f,(24-frame.y())/16f,frame.z()/16f);
            poses.scale(frame.scale(),-frame.scale(),frame.scale());
            frame.mesh().submit(frame.pose(),poses,collector,frame.texture(),light,OverlayTexture.NO_OVERLAY,!mirror);
        }finally{poses.popPose();}
    }
}
