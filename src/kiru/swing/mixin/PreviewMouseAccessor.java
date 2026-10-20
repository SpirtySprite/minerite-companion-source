package kiru.swing.mixin;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=MouseHandler.class,remap=false)
public interface PreviewMouseAccessor {
    @Accessor("xpos") void companion$previewX(double x);
    @Accessor("ypos") void companion$previewY(double y);
}
