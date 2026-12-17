package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.List;
import kiru.swing.appearance.DenseFaces;
import kiru.swing.appearance.SharedGeometry;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(value = ItemFeatureRenderer.Submit.class, remap = false)
public abstract class DenseItemSubmitMixin {
    @Shadow @Final private List<BakedQuad> quads;

    @WrapMethod(method = "hasTranslucency")
    private boolean vector$translucency(Operation<Boolean> original) {
        if (quads instanceof SharedGeometry<?> layer && layer.model() instanceof DenseFaces model)
            return model.translucent();
        return original.call();
    }
}
