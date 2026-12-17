package kiru.swing.mixin;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import org.joml.Matrix4f;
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

    // Glyphs in a string normally share all three bindings. Check the lightmap too, as it can rotate.
    @Unique private static TextureSetup vector$lastGlyph;
    @WrapOperation(method="textureSetup",require=0,at=@At(value="INVOKE",
        target="Lnet/minecraft/client/gui/render/TextureSetup;singleTextureWithLightmap(Lcom/mojang/blaze3d/textures/GpuTextureView;Lcom/mojang/blaze3d/textures/GpuSampler;)Lnet/minecraft/client/gui/render/TextureSetup;"))
    private TextureSetup vector$glyphTexture(GpuTextureView view,GpuSampler sampler,Operation<TextureSetup> original){
        TextureSetup last=vector$lastGlyph;
        if(last!=null&&last.texure0()==view&&last.sampler0()==sampler
            &&last.texure2()==Minecraft.getInstance().gameRenderer.lightmap())return last;
        return vector$lastGlyph=original.call(view,sampler);
    }

    // Built-in sheet glyphs consume the matrix immediately. Leave third-party renderables alone.
    @Unique private static final ThreadLocal<Matrix4f> vector$glyphPose=ThreadLocal.withInitial(Matrix4f::new);
    @WrapOperation(method="buildVertices",require=0,at=@At(value="NEW",target="()Lorg/joml/Matrix4f;"))
    private Matrix4f vector$glyphMatrix(Operation<Matrix4f> original){
        return renderable instanceof UiGlyphStyleAccessor?vector$glyphPose.get().identity():original.call();
    }
}
