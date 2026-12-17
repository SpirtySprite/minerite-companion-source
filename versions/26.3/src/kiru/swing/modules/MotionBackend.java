package kiru.swing.modules;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class MotionBackend {
    public static final String WORLD_DRAW = "Lnet/minecraft/client/renderer/LevelRenderer;render("
        + "Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Z"
        + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;"
        + "Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lorg/joml/Vector4f;ZZ)V";
    // Let RenderPearl's current resource cache compile on first use, even after a pack change.
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
        .withLocation(Identifier.parse("kiru:pipeline/motion_blur"))
        .withVertexShader(Identifier.parse("minecraft:core/screenquad"))
        .withFragmentShader(Identifier.parse("kiru:post/motion_blur"))
        .withShaderDefine("VECTOR_EXPLICIT_IO")
        .withBindGroupLayout(BindGroupLayout.builder().withUniform("Scene", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("Depth", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("VectorMotion", UniformType.UNIFORM_BUFFER).build())
        .withColorTargetState(ColorTargetState.DEFAULT)
        .build();

    private static final RenderPipeline CLASSIC = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
        .withLocation(Identifier.parse("kiru:pipeline/world_trail"))
        .withVertexShader(Identifier.parse("minecraft:core/screenquad"))
        .withFragmentShader(Identifier.parse("kiru:post/world_trail"))
        .withShaderDefine("VECTOR_EXPLICIT_IO")
        .withBindGroupLayout(BindGroupLayout.builder().withUniform("Scene", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("VectorMotion", UniformType.UNIFORM_BUFFER).build())
        .withColorTargetState(new ColorTargetState(new BlendFunction(
            BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE)))
        .build();

    static boolean available(boolean classic) {
        return RenderSystem.getCompiledPipelineNullable(classic ? CLASSIC : PIPELINE) != null;
    }

    static GpuBuffer createUniforms() {
        return RenderSystem.getDevice().createBuffer(() -> "Vector motion", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM, MotionHistory.BYTES);
    }

    static void bind(RenderPass pass, GpuTextureView scene, GpuTextureView depth) {
        pass.setPipeline(RenderSystem.getCompiledPipeline(depth == null ? CLASSIC : PIPELINE));
        RenderSystem.bindDefaultUniforms(pass);
        var samplers = RenderSystem.getSamplerCache();
        pass.setUniform("Scene", scene, samplers.getClampToEdge(FilterMode.NEAREST));
        if (depth != null) pass.setUniform("Depth", depth, samplers.getClampToEdge(FilterMode.NEAREST));
    }

    private MotionBackend() {}
}
