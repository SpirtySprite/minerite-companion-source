package kiru.swing.mixin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=LevelRenderer.class,remap=false)
public abstract class BlockOverlayMixin {
    @Inject(method="submitBlockOutline",at=@At("HEAD"),cancellable=true)
    private void kiru$blockOverlay(PoseStack pose,SubmitNodeCollector collector,LevelRenderState level,CallbackInfo ci){
        if((kiru.swing.modules.RemoteModules.allowed("overlay")&&kiru.swing.modules.BlockOverlay.settings().enabled)){kiru.swing.modules.BlockOverlay.submit(pose,collector,level);ci.cancel();}
    }
}
