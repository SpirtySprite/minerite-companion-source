package kiru.swing.mixin;

import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ItemStackRenderState.LayerRenderState.class, remap = false)
public interface ItemLayerAccessor {
    @Mutable @Accessor("quads")
    void vector$setFaces(List<BakedQuad> faces);
}
