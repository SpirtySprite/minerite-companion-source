package kiru.swing.mixin;
import kiru.swing.hud.Nameplates;
import net.minecraft.client.renderer.SubmitNodeCollection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=SubmitNodeCollection.class,remap=false)
public abstract class NameplateBackgroundMixin {
    @Redirect(method="submitNameTag",at=@At(value="INVOKE",target="Lnet/minecraft/util/ARGB;color(FI)I"))
    private int companion$background(float alpha,int color){return Nameplates.background(alpha,color);}
}
