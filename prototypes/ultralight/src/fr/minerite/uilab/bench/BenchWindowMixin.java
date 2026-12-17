package fr.minerite.uilab.bench;

import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Leave the user's desktop focus alone when running an offscreen disposable comparison. */
@Mixin(value=Minecraft.class,remap=false)
public abstract class BenchWindowMixin {
    @Redirect(method="<init>",require=0,at=@At(value="INVOKE",target="Lorg/lwjgl/glfw/GLFW;glfwShowWindow(J)V"))
    private void bench$show(long window) {
        if (!Boolean.getBoolean("companion.uilab.disposable") || !Boolean.getBoolean("companion.bench.hidden"))
            GLFW.glfwShowWindow(window);
    }
}
