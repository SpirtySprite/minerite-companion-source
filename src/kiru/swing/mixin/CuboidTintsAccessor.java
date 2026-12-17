package kiru.swing.mixin;

import java.util.List;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value=CuboidItemModelWrapper.class,remap=false)
public interface CuboidTintsAccessor {
    @Accessor("tints") List<?> vector$tints();
}
