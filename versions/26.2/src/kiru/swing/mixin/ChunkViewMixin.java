package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only 26.2 makes a copy per section. The uniform writer reads the snapshot within this render pass. */
@Mixin(value = LevelRenderer.class, remap = false)
public abstract class ChunkViewMixin {
    @WrapOperation(method = "prepareChunkRenders", require = 0,
        at = @At(value = "NEW", target = "(Lorg/joml/Matrix4fc;)Lorg/joml/Matrix4f;"))
    private Matrix4f vector$view(Matrix4fc view, Operation<Matrix4f> original,
                               @Share("vectorView") LocalRef<Matrix4f> snapshot) {
        if (snapshot.get() == null) snapshot.set(original.call(view));
        return snapshot.get();
    }
}
