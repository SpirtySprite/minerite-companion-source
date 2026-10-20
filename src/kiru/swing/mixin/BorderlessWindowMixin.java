package kiru.swing.mixin;

import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.Window;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.Platform;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Window.class, remap = false)
public abstract class BorderlessWindowMixin {
    @Shadow @Final private long handle;
    @Shadow private boolean fullscreen;
    @Shadow private int windowedX;
    @Shadow private int windowedY;
    @Shadow private int windowedWidth;
    @Shadow private int windowedHeight;
    @Shadow private int x;
    @Shadow private int y;
    @Shadow private int width;
    @Shadow private int height;
    @Shadow public abstract Monitor findBestMonitor();
    @Unique private boolean kiru$borderless;
    @Unique private boolean kiru$wasMaximized;
    @Unique private int kiru$decoration;
    @Unique private int kiru$resizable;
    @Unique private int kiru$autoIconify;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;createWindow(Lcom/mojang/blaze3d/systems/GpuBackend;IILjava/lang/String;J)J"), index = 4)
    private long kiru$createWindowed(long monitor) { return Platform.get() == Platform.WINDOWS ? 0L : monitor; }

    @Inject(method = "setMode", at = @At("HEAD"), cancellable = true)
    private void kiru$borderlessMode(CallbackInfo callback) {
        if (Platform.get() != Platform.WINDOWS) { return; }
        if (fullscreen) {
            var monitor = findBestMonitor();
            if (monitor == null) { return; }
            if (!kiru$borderless) {
                int[] px = new int[1], py = new int[1], pw = new int[1], ph = new int[1];
                GLFW.glfwGetWindowPos(handle, px, py); GLFW.glfwGetWindowSize(handle, pw, ph);
                windowedX = px[0]; windowedY = py[0];
                windowedWidth = Math.max(320, pw[0]); windowedHeight = Math.max(240, ph[0]);
                kiru$decoration = GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_DECORATED);
                kiru$resizable = GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_RESIZABLE);
                kiru$autoIconify = GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_AUTO_ICONIFY);
                kiru$wasMaximized = GLFW.glfwGetWindowAttrib(handle, GLFW.GLFW_MAXIMIZED) == GLFW.GLFW_TRUE;
                if (kiru$wasMaximized) { GLFW.glfwRestoreWindow(handle); }
            }
            var desktop = monitor.currentMode();
            kiru$borderless = true;
            x = monitor.x(); y = monitor.y(); width = desktop.getWidth(); height = desktop.getHeight();
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_RESIZABLE, GLFW.GLFW_FALSE);
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_AUTO_ICONIFY, GLFW.GLFW_FALSE);
            GLFW.glfwSetWindowMonitor(handle, 0L, x, y, width, height, GLFW.GLFW_DONT_CARE);
            callback.cancel();
        } else if (kiru$borderless) {
            kiru$borderless = false;
            x = windowedX; y = windowedY; width = windowedWidth; height = windowedHeight;
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, kiru$decoration);
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_RESIZABLE, kiru$resizable);
            GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_AUTO_ICONIFY, kiru$autoIconify);
            GLFW.glfwSetWindowMonitor(handle, 0L, x, y, width, height, GLFW.GLFW_DONT_CARE);
            if (kiru$wasMaximized) { GLFW.glfwMaximizeWindow(handle); }
            callback.cancel();
        }
    }

    @Inject(method = "isSoftScreen", at = @At("HEAD"), cancellable = true)
    private void kiru$exactFramebuffer(CallbackInfoReturnable<Boolean> callback) {
        if (Platform.get() == Platform.WINDOWS && kiru$borderless) { callback.setReturnValue(false); }
    }
}
