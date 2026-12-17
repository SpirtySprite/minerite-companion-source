package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kiru.swing.appearance.LiveReload;
import kiru.swing.compat.NativeInput;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only unwrap for input. In particular runTick and reloadResourcePacks still see LoadingOverlay. */
@Mixin(value={Minecraft.class,MouseHandler.class,KeyboardHandler.class},remap=false)
public abstract class ReloadInputMixin {
    @ModifyExpressionValue(method={"tick","onButton","onScroll","handleAccumulatedMovement","charTyped",NativeInput.PREEDIT},
        at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;"))
    private Overlay vector$input(Overlay overlay) {
        return LiveReload.blocking(overlay);
    }
}
