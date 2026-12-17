package kiru.swing.modules;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.BlendFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class MotionBackend {
    public static final String WORLD_DRAW = "Lnet/minecraft/client/renderer/LevelRenderer;render("
        + "Lcom/mojang/blaze3d/resource/GraphicsResourceAllocator;Lnet/minecraft/client/DeltaTracker;Z"
        + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lorg/joml/Matrix4fc;"
        + "Lcom/mojang/blaze3d/buffers/GpuBufferSlice;Lorg/joml/Vector4f;Z)V";
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
        .withLocation(Identifier.parse("kiru:pipeline/motion_blur"))
        .withVertexShader(Identifier.parse("minecraft:core/screenquad"))
        .withFragmentShader(Identifier.parse("kiru:post/motion_blur"))
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("Scene").withSampler("Depth")
            .withUniform("VectorMotion", UniformType.UNIFORM_BUFFER).build())
        .build();

    private static final RenderPipeline CLASSIC = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
        .withLocation(Identifier.parse("kiru:pipeline/world_trail"))
        .withVertexShader(Identifier.parse("minecraft:core/screenquad"))
        .withFragmentShader(Identifier.parse("kiru:post/world_trail"))
        .withBindGroupLayout(BindGroupLayout.builder().withSampler("Scene")
            .withUniform("VectorMotion", UniformType.UNIFORM_BUFFER).build())
        .withColorTargetState(new ColorTargetState(new BlendFunction(
            BlendFactor.SRC_ALPHA, BlendFactor.ONE_MINUS_SRC_ALPHA, BlendFactor.ZERO, BlendFactor.ONE)))
        .build();

    static boolean available(boolean classic) {
        return RenderSystem.getDevice().precompilePipeline(classic ? CLASSIC : PIPELINE).isValid();
    }

    static GpuBuffer createUniforms() {
        return RenderSystem.getDevice().createBuffer(() -> "Vector motion", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_UNIFORM, MotionHistory.BYTES);
    }

    static void bind(RenderPass pass, GpuTextureView scene, GpuTextureView depth) {
        pass.setPipeline(depth == null ? CLASSIC : PIPELINE);
        RenderSystem.bindDefaultUniforms(pass);
        var samplers = RenderSystem.getSamplerCache();
        pass.bindTexture("Scene", scene, samplers.getClampToEdge(FilterMode.NEAREST));
        if (depth != null) pass.bindTexture("Depth", depth, samplers.getClampToEdge(FilterMode.NEAREST));
    }

    private MotionBackend() {}
}
