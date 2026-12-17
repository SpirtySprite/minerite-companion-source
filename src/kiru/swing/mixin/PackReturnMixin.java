package kiru.swing.mixin;

import kiru.swing.appearance.LiveReload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value=OptionsScreen.class,remap=false)
public abstract class PackReturnMixin {
    // Done on the resource pack picker returns to play only when it actually starts a reload.
    @ModifyArg(method="applyPacks",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/Gui;setScreen(Lnet/minecraft/client/gui/screens/Screen;)V"),index=0)
    private Screen vector$resumeGame(Screen next) {
        var overlay=Minecraft.getInstance().gui.overlay();
        return overlay instanceof LiveReload live && live.vector$isLiveReload() ? null : next;
    }
}
