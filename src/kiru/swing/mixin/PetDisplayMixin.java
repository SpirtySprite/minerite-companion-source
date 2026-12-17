package kiru.swing.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.state.DisplayEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import kiru.swing.modules.PetStudio;
import kiru.swing.cosmetics.PetSkin;

@Mixin(value=DisplayRenderer.class,remap=false)
public abstract class PetDisplayMixin {
    @Unique private final java.util.Map<DisplayEntityRenderState,Display> vector$parts=new java.util.WeakHashMap<>();
    @Inject(method="extractRenderState(Lnet/minecraft/world/entity/Display;Lnet/minecraft/client/renderer/entity/state/DisplayEntityRenderState;F)V",at=@At("TAIL"))
    private void vector$extract(Display entity,DisplayEntityRenderState state,float partial,CallbackInfo ci){
        if(PetStudio.role(entity)!=0)vector$parts.put(state,entity);
        else if(!vector$parts.isEmpty())vector$parts.remove(state);
    }
    @Inject(method="submit(Lnet/minecraft/client/renderer/entity/state/DisplayEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",at=@At("HEAD"),cancellable=true)
    private void vector$render(DisplayEntityRenderState state,PoseStack poses,SubmitNodeCollector out,CameraRenderState camera,CallbackInfo ci){
        if(vector$parts.isEmpty())return;
        var entity=vector$parts.get(state);
        if(entity==null)return;
        int role=PetStudio.role(entity);
        if(role==0 || !PetSkin.ready())return;
        if(role==1)PetSkin.draw(poses,out,state.lightCoords,entity.getYRot());
        ci.cancel();
    }
}
