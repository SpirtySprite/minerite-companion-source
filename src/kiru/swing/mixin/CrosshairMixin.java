package kiru.swing.mixin;
import kiru.swing.hud.CrosshairRenderer;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=Hud.class,remap=false)
public abstract class CrosshairMixin {
    @Redirect(method="extractCrosshair",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V",ordinal=0))
    private void companion$crosshair(GuiGraphicsExtractor g,RenderPipeline pipeline,Identifier sprite,int x,int y,int w,int h){
        if((kiru.swing.modules.RemoteModules.allowed("crosshair")&&CrosshairRenderer.settings().enabled))CrosshairRenderer.game(g);else g.blitSprite(pipeline,sprite,x,y,w,h);
    }
}
