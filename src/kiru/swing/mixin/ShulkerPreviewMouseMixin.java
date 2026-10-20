package kiru.swing.mixin;
import kiru.swing.ui.ShulkerPreview;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=MouseHandler.class,remap=false)
public abstract class ShulkerPreviewMouseMixin {
    @Redirect(method="onButton",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"))
    private boolean companion$click(Screen screen,MouseButtonEvent event,boolean twice){return ShulkerPreview.click(screen,event.button())||screen.mouseClicked(event,twice);}
    @Redirect(method="onButton",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z"))
    private boolean companion$release(Screen screen,MouseButtonEvent event){return ShulkerPreview.mouseRelease(screen,event.button())||screen.mouseReleased(event);}
    @Redirect(method="onScroll",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean companion$scroll(Screen screen,double x,double y,double dx,double dy){return ShulkerPreview.capture(screen)||screen.mouseScrolled(x,y,dx,dy);}
    @Redirect(method="handleAccumulatedMovement",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"))
    private boolean companion$drag(Screen screen,MouseButtonEvent event,double dx,double dy){return ShulkerPreview.drag(screen)||screen.mouseDragged(event,dx,dy);}
    @Redirect(method="handleAccumulatedMovement",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;mouseMoved(DD)V"))
    private void companion$move(Screen screen,double x,double y){if(!ShulkerPreview.capture(screen))screen.mouseMoved(x,y);}
}
