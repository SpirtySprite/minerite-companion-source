package kiru.swing.mixin;

import kiru.swing.modules.ModuleSettings;
import kiru.swing.modules.PickaxeLibrary;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(value = ItemStack.class, remap = false)
public abstract class PickaxeGlintMixin {
    @Inject(method = "hasFoil", at = @At("HEAD"), cancellable = true)
    private void kiru$glint(CallbackInfoReturnable<Boolean> callback) {
        var appearance = ModuleSettings.data.appearance;
        if (appearance != null && appearance.enabled && PickaxeLibrary.pickaxe((ItemStack) (Object) this) && kiru.swing.modules.RemoteModules.allowed("studio")) {
            callback.setReturnValue(appearance.glint);
        }
    }
}
