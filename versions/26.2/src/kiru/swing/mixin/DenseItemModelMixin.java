package kiru.swing.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import kiru.swing.appearance.DenseFaces;
import kiru.swing.appearance.SharedGeometry;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CuboidItemModelWrapper.class, remap = false)
public abstract class DenseItemModelMixin {
    @Shadow @Final private QuadCollection quads;
    @Unique private volatile DenseFaces vector$baked;

    // 26.2 appends the same immutable QuadCollection into the layer every frame.
    // Leave custom lists and partially populated layers in the hands of their owners.
    @WrapOperation(method = "update", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;prepareQuadList()Ljava/util/List;"))
    private List<BakedQuad> vector$reuseFaces(ItemStackRenderState.LayerRenderState layer,
                                             Operation<List<BakedQuad>> original) {
        var target = original.call(layer);
        if ((target.getClass() != ArrayList.class && !(target instanceof SharedGeometry<?>)) || !target.isEmpty()
                || quads.getAll().size() < SharedGeometry.MIN_FACES || !(quads.getAll() instanceof ImmutableList<BakedQuad> source))
            return target;
        var prepared = vector$baked;
        if (prepared == null || prepared.faces() != source) vector$baked = prepared = new DenseFaces(source);
        SharedGeometry<BakedQuad> shared;
        if (target instanceof SharedGeometry<BakedQuad> existing) {
            shared = existing;
        } else {
            shared = new SharedGeometry<>();
            ((ItemLayerAccessor) (Object) layer).vector$setFaces(shared);
        }
        shared.prepare(prepared);
        return shared;
    }
}
