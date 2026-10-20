package kiru.swing.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import kiru.swing.hud.Nameplates;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=EntityRenderer.class,remap=false)
public abstract class NameplateMixin {
    @Redirect(method="submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/SubmitNodeCollector;submitNameTag(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/phys/Vec3;ILnet/minecraft/network/chat/Component;ZILnet/minecraft/client/renderer/state/level/CameraRenderState;)V"),require=2)
    private void companion$name(SubmitNodeCollector collector,PoseStack pose,Vec3 attachment,int y,Component text,boolean seeThrough,int light,CameraRenderState camera,EntityRenderState state,PoseStack originalPose,SubmitNodeCollector originalCollector,CameraRenderState originalCamera,int originalY){
        Nameplates.submit(state,collector,pose,attachment,y,text,seeThrough,light,camera);
    }
}
