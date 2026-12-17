package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import kiru.swing.appearance.LiveReload;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=Gui.class,remap=false)
public abstract class ReloadGuiMixin {
    @ModifyExpressionValue(method={"isPausing","handleKeybinds"},
        at=@At(value="FIELD",target="Lnet/minecraft/client/gui/Gui;overlay:Lnet/minecraft/client/gui/screens/Overlay;"))
    private Overlay vector$pauseAndCommands(Overlay overlay) {
        return LiveReload.blocking(overlay);
    }
}
