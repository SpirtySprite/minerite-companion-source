package kiru.swing.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardHandler.class, remap = false)
public abstract class AddonKeyboardMixin {
    @Inject(method = "keyPress", at = @At("HEAD"))
    private void companion$addonKey(long window, int action, KeyEvent event, CallbackInfo callback) {
        if (action == 1) kiru.swing.addons.AddonManager.keyPressed(event.key());
    }
}
