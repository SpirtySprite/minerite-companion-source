package kiru.swing.mixin;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value=GuiGraphicsExtractor.class,remap=false)
public interface TransitionBlitAccessor {
    @Invoker("innerBlit")
    void companion$blit(RenderPipeline pipeline,GpuTextureView texture,GpuSampler sampler,int x0,int y0,int x1,int y1,float u0,float u1,float v0,float v1,int color);
}
