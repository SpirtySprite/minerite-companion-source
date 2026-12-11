package kiru.swing.mixin;

import kiru.swing.menus.WorkstationSkin;
import kiru.swing.ui.UiOptions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphicsExtractor.class)
public abstract class WorkstationTextureMixin {
    @ModifyVariable(method="blit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIFFIIIIIII)V",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private Identifier vector$backplate(Identifier source){return WorkstationSkin.background(source);}

    @ModifyVariable(method="text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)V",at=@At("HEAD"),argsOnly=true,ordinal=2)
    private int vector$caption(int color){
        return color==0xff404040&&WorkstationSkin.active()?UiOptions.current.text():color;
    }
}
