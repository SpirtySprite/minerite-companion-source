package kiru.swing.mixin;

import kiru.swing.front.MinecraftMenuStyle;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.ClientSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=AbstractButton.class,remap=false)
public abstract class MinecraftMenuButtonMixin {
    @Inject(method="extractDefaultSprite",at=@At("HEAD"),cancellable=true)
    private void companion$buttonSurface(GuiGraphicsExtractor graphics, CallbackInfo info) {
        if (!MinecraftMenuStyle.active()) return;
        var button = (AbstractButton)(Object)this;
        boolean selected = button.active && button.isHoveredOrFocused();
        int x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight();
        // Vanilla paints its own white labels, focus, icons and narration on this backplate.
        UiTheme.roundedRaw(graphics,x,y,w,h,selected ? UiTheme.ACCENT : ClientSkin.LINE);
        UiTheme.roundedRaw(graphics,x+1,y+1,w-2,h-2,button.active ? selected ? ClientSkin.LINE : ClientSkin.RAISED : ClientSkin.CANVAS);
        info.cancel();
    }
}
