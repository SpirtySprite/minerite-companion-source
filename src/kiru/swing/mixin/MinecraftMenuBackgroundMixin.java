package kiru.swing.mixin;

import kiru.swing.front.MinecraftMenuStyle;
import kiru.swing.hud.UiTheme;
import kiru.swing.ui.ClientSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=Screen.class,remap=false)
public abstract class MinecraftMenuBackgroundMixin {
    @Inject(method="extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V",at=@At("HEAD"),cancellable=true)
    private void companion$background(GuiGraphicsExtractor graphics,int x,int y,int width,int height,CallbackInfo info) {
        if (!MinecraftMenuStyle.active()) return;
        graphics.fill(x,y,x+width,y+height,UiTheme.alpha(ClientSkin.CANVAS,.91f));
        info.cancel();
    }
}
