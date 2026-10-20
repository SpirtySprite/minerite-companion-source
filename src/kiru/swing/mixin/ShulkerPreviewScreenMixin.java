package kiru.swing.mixin;
import kiru.swing.ui.ShulkerPreview;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=Screen.class,remap=false)
public abstract class ShulkerPreviewScreenMixin {
    @ModifyVariable(method="extractRenderStateWithTooltipAndSubtitles",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private int companion$previewX(int x){return ShulkerPreview.menuX((Screen)(Object)this,x);}
    @ModifyVariable(method="extractRenderStateWithTooltipAndSubtitles",at=@At("HEAD"),argsOnly=true,ordinal=1)
    private int companion$previewY(int y){return ShulkerPreview.menuY((Screen)(Object)this,y);}
    @Inject(method="extractRenderStateWithTooltipAndSubtitles",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;extractDeferredElements(IIF)V"))
    private void companion$preview(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){ShulkerPreview.draw((Screen)(Object)this,g);}
}
