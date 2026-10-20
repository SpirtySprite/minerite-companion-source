package kiru.swing.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import kiru.swing.hud.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = EditBox.class, remap = false)
public abstract class ModuleInputStyleMixin {
    @Redirect(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private void kiru$moduleInput(GuiGraphicsExtractor g, RenderPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
        var screen = Minecraft.getInstance().gui.screen();
        if (screen == null || !screen.getClass().getName().startsWith("kiru.swing.")) { g.blitSprite(pipeline, sprite, x, y, w, h); return; }
        var box = (EditBox) (Object) this;
        UiTheme.rounded(g, x, y, w, h, box.isFocused() ? 0xFF727272 : 0xFF3C3C3C);
        UiTheme.rounded(g, x + 1, y + 1, w - 2, h - 2, 0xFF202020);
        box.setTextColor(UiTheme.TEXT); box.setTextShadow(false);
    }
}
