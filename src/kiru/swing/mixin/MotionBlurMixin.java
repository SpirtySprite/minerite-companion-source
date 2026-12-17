package kiru.swing.mixin;

import kiru.swing.modules.ModuleSettings;
import kiru.swing.modules.MotionBackend;
import kiru.swing.modules.MotionBlurPass;
import kiru.swing.modules.RemoteModules;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GameRenderer.class, remap = false)
public abstract class MotionBlurMixin {
    @Unique private MotionBlurPass vector$motion;

    // Here the world depth is still intact. Hands, screen effects and the HUD are drawn afterwards.
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = MotionBackend.WORLD_DRAW, shift = At.Shift.AFTER))
    private void vector$worldMotion(CallbackInfo ci) {
        var settings = ModuleSettings.data.motionBlur;
        if (settings == null || !settings.enabled || settings.strength == 0 || !RemoteModules.allowed("motionblur")) {
            if (vector$motion != null) vector$releaseMotion();
            return;
        }
        if (vector$motion == null) vector$motion = new MotionBlurPass();
        var renderer = (GameRenderer) (Object) this;
        vector$motion.render(renderer.mainRenderTarget(), renderer.gameRenderState().levelRenderState.cameraRenderState, settings);
    }

    @Inject(method = {"resize", "setLevel", "close"}, at = @At("HEAD"))
    private void vector$resetMotion(CallbackInfo ci) {
        vector$releaseMotion();
    }

    @Unique private void vector$releaseMotion() {
        if (vector$motion != null) {
            vector$motion.close();
            vector$motion = null;
        }
    }
}
