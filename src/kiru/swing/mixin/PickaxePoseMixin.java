package kiru.swing.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import kiru.swing.modules.*;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ItemStackRenderState.class,remap=false)
public abstract class PickaxePoseMixin implements PickaxePoseState {
    @Unique private PickaxePose kiru$pose;
    @Override public void kiru$setPickaxePose(PickaxePose pose){kiru$pose=pose;}
    @Inject(method="clear",at=@At("HEAD"))
    private void kiru$clear(CallbackInfo ci){kiru$pose=null;}
    @Inject(method="submit",at=@At("HEAD"))
    private void kiru$apply(PoseStack poses,SubmitNodeCollector collector,int light,int overlay,int outline,CallbackInfo ci){
        if(kiru$pose!=null){poses.pushPose();PickaxeTransforms.apply(poses,kiru$pose);}
    }
    @Inject(method="submit",at=@At("RETURN"))
    private void kiru$restore(PoseStack poses,SubmitNodeCollector collector,int light,int overlay,int outline,CallbackInfo ci){
        if(kiru$pose!=null)poses.popPose();
    }
}
