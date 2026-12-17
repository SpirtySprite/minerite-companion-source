package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import kiru.swing.compat.MinecraftAccess;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.chunk.SectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Scope reuse to a single vanilla render pass. Never keep buffer offsets across uploads or frames. */
@Mixin(value=LevelRenderer.class,remap=false)
public abstract class ChunkPreparationMixin {
    @WrapOperation(method=MinecraftAccess.SECTION_DRAW_LOOP,require=0,
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;values()[Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;"))
    private ChunkSectionLayer[] vector$layers(Operation<ChunkSectionLayer[]> original,
                                             @Share("vectorLayers") LocalRef<ChunkSectionLayer[]> layers) {
        if(layers.get()==null)layers.set(original.call());
        return layers.get();
    }

    // Vanilla already discards the result for an absent draw. Skip the GPU allocation map lookup too.
    @WrapOperation(method=MinecraftAccess.SECTION_DRAW_LOOP,require=0,
        at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;getRenderSectionSlice(Lnet/minecraft/client/renderer/chunk/SectionMesh;Lnet/minecraft/client/renderer/chunk/ChunkSectionLayer;)Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSectionBufferSlice;"))
    private SectionRenderDispatcher.RenderSectionBufferSlice vector$slice(SectionRenderDispatcher dispatcher,
            SectionMesh mesh,ChunkSectionLayer layer,Operation<SectionRenderDispatcher.RenderSectionBufferSlice> original,
            @Local SectionMesh.SectionDraw draw) {
        return draw==null?null:original.call(dispatcher,mesh,layer);
    }
}
