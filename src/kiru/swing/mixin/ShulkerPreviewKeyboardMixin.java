package kiru.swing.mixin;
import kiru.swing.ui.ShulkerPreview;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(value=KeyboardHandler.class,remap=false)
public abstract class ShulkerPreviewKeyboardMixin {
    @Redirect(method="keyPress",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"))
    private boolean companion$key(Screen screen,KeyEvent event){return ShulkerPreview.key(screen,event)||screen.keyPressed(event);}
    @Redirect(method="keyPress",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;keyReleased(Lnet/minecraft/client/input/KeyEvent;)Z"))
    private boolean companion$release(Screen screen,KeyEvent event){return ShulkerPreview.release(screen,event)||screen.keyReleased(event);}
    @Redirect(method="charTyped",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/Screen;charTyped(Lnet/minecraft/client/input/CharacterEvent;)Z"))
    private boolean companion$type(Screen screen,CharacterEvent event){return ShulkerPreview.capture(screen)||screen.charTyped(event);}
}
