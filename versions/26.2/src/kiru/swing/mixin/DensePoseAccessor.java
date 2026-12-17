package kiru.swing.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = PoseStack.Pose.class, remap = false)
public interface DensePoseAccessor {
    @Accessor("trustedNormals") boolean vector$trustedNormals();
}
