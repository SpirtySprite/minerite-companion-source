package kiru.swing.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import kiru.swing.modules.NoelCalendar;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=LevelRenderer.class,remap=false)
public abstract class NoelHologramMixin {
    @Inject(method="submitEntities",at=@At("RETURN"))
    private void companion$noel(PoseStack pose,LevelRenderState level,SubmitNodeCollector collector,CallbackInfo ci){
        NoelCalendar.submit(pose,level,collector);
    }
}
