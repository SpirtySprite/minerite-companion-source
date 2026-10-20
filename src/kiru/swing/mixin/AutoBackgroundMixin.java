package kiru.swing.mixin;

import kiru.swing.modules.AutoMining;
import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class AutoBackgroundMixin {
    @Inject(method = "pauseIfInactive", at = @At("HEAD"), cancellable = true)
    private void kiru$keepAutoMiningRunning(CallbackInfo callback) {
        if (AutoMining.active()) { callback.cancel(); }
    }

    
    @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;isMouseGrabbed()Z"))
    private boolean kiru$backgroundAttack(MouseHandler mouse) {
        return mouse.isMouseGrabbed() || (AutoMining.active() && ModuleSettings.data.autoMining.mine);
    }
}
