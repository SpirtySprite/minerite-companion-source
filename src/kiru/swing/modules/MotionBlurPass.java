package kiru.swing.modules;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Optional;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;

/** Render thread only. Both filters reuse a single full-size colour texture. */
public final class MotionBlurPass implements AutoCloseable {
    private static volatile boolean unavailable;
    private final MotionHistory history = new MotionHistory();
    private final ByteBuffer parameters = ByteBuffer.allocateDirect(MotionHistory.BYTES).order(ByteOrder.nativeOrder());
    private GpuTexture scratch;
    private GpuTextureView view;
    private GpuBuffer uniforms;
    private CameraType previousView;
    private Entity previousCamera;
    private boolean failed;

    public static boolean unavailable() { return unavailable; }

    public void render(RenderTarget target, CameraRenderState camera, MotionBlurSettings settings) {
        if (failed) return;
        var mc = Minecraft.getInstance();
        var entity = mc.getCameraEntity();
        if (camera == null || !camera.initialized || camera.isPanoramicMode || entity == null
                || mc.level == null || !mc.isWindowActive() || mc.isPaused() || mc.gui.screen() != null
                || target.getColorTextureView() == null
                || (settings.style == MotionBlurSettings.Style.DIRECTIONAL && target.getDepthTextureView() == null)) {
            history.reset();
            previousCamera = null;
            return;
        }
        var mode = mc.options.getCameraType();
        // Camera entities can be replaced during respawn or lack a network ID entirely.
        if (previousView != mode || previousCamera != entity) history.reset();
        previousView = mode;
        previousCamera = entity;
        drawWorld(target, camera, settings, System.nanoTime());
    }

    void drawWorld(RenderTarget target, CameraRenderState camera, MotionBlurSettings settings, long now) {
        var device = RenderSystem.getDevice();
        var action = history.advance(now, target.width, target.height, camera.pos.x, camera.pos.y, camera.pos.z,
                camera.projectionMatrix, camera.viewRotationMatrix, device.getDeviceInfo().isZZeroToOne(), settings);
        if (action == MotionHistory.Action.SKIP) return;
        boolean classic = action != MotionHistory.Action.DIRECTIONAL;
        try {
            if (!MotionBackend.available(classic)) {
                failed = unavailable = true;
                previousCamera = null;
                releaseBuffers();
                return;
            }
            unavailable = false;
            var scene = target.getColorTexture();
            if (scratch == null || scratch.getWidth(0) != target.width || scratch.getHeight(0) != target.height
                    || scratch.getFormat() != scene.getFormat()) {
                releaseBuffers();
                scratch = device.createTexture("Vector motion scene", GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                    scene.getFormat(), target.width, target.height, 1, 1);
                view = device.createTextureView(scratch);
                uniforms = MotionBackend.createUniforms();
                if (classic) action = MotionHistory.Action.SEED;
            }
            var encoder = device.createCommandEncoder();
            if (!classic) encoder.copyTextureToTexture(scene, scratch, 0, 0, 0, 0, 0, target.width, target.height);
            if (action != MotionHistory.Action.SEED) {
                history.write(parameters.clear());
                encoder.writeToBuffer(uniforms.slice(), parameters);
                try (var pass = encoder.createRenderPass(() -> "Vector motion blur", target.getColorTextureView(), Optional.empty())) {
                    MotionBackend.bind(pass, view, classic ? null : target.getDepthTextureView());
                    pass.setUniform("VectorMotion", uniforms);
                    pass.draw(3, 1, 0, 0);
                }
            }
            // Capture the composite before Minecraft adds the hand, screen overlays or HUD.
            if (classic) encoder.copyTextureToTexture(scene, scratch, 0, 0, 0, 0, 0, target.width, target.height);
        } catch (RuntimeException | LinkageError incompatible) {
            failed = unavailable = true;
            previousCamera = null;
            releaseBuffers();
            System.getLogger("Vector").log(System.Logger.Level.WARNING, "Motion blur unavailable on this renderer", incompatible);
        }
    }

    private void releaseBuffers() {
        if (view != null) { view.close(); view = null; }
        if (scratch != null) { scratch.close(); scratch = null; }
        if (uniforms != null) { uniforms.close(); uniforms = null; }
    }

    @Override public void close() {
        releaseBuffers();
        previousCamera = null;
        history.reset();
        unavailable = false;
    }
}
