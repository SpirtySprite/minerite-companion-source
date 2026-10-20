package kiru.swing.mixin;

import com.mojang.blaze3d.textures.FilterMode;
import kiru.swing.ui.UiFontSampling;
import net.minecraft.client.gui.font.TextRenderable;
import net.minecraft.client.renderer.state.gui.GlyphRenderState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value=GlyphRenderState.class,remap=false)
public abstract class UiFontSamplerMixin {
    @Shadow @Final private TextRenderable renderable;
    @ModifyArg(method="textureSetup",at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/systems/SamplerCache;getClampToEdge(Lcom/mojang/blaze3d/textures/FilterMode;)Lcom/mojang/blaze3d/textures/GpuSampler;"),index=0)
    private FilterMode companion$fontFilter(FilterMode original){
        return renderable instanceof UiGlyphStyleAccessor glyph&&UiFontSampling.smooth(glyph.companion$style())?FilterMode.LINEAR:original;
    }
}
