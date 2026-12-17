package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.List;
import kiru.swing.appearance.DenseFaces;
import kiru.swing.appearance.SharedGeometry;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ItemFeatureRenderer.class, remap = false)
public abstract class DenseItemRendererMixin extends RenderTypeFeatureRenderer<ItemFeatureRenderer.Submit> {
    @Inject(method = "prepareMainSubmit", at = @At("HEAD"), cancellable = true)
    private void vector$batch(ItemFeatureRenderer.Submit submit, CallbackInfo ci) {
        if (submit.quads() instanceof SharedGeometry<?> layer && layer.model() instanceof DenseFaces model) {
            var batch = model.batch();
            if (batch != null && batch.write(getVertexBuilder(batch.type()), submit)) ci.cancel();
        }
    }

    // These three read-only loops can use Guava's direct iterator. Mutable callers still
    // get the original layer and retain normal listIterator/remove/set semantics.
    @ModifyExpressionValue(method = {"prepareMainSubmit", "prepareOutlineSubmit", "prepareFoilSubmit"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit;quads()Ljava/util/List;"))
    private List<BakedQuad> vector$readFaces(List<BakedQuad> faces) {
        if (faces instanceof SharedGeometry<BakedQuad> layer) {
            var model = layer.model();
            if (model != null) return model.faces();
        }
        return faces;
    }
}
