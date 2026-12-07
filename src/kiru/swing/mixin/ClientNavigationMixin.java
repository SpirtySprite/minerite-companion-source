package kiru.swing.mixin;

import kiru.swing.modules.QuickActionsScreen;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=KeyboardHandler.class,remap=false)
public abstract class ClientNavigationMixin {
    @Inject(method="keyPress",at=@At("HEAD"),cancellable=true)
    private void companion$switcher(long window,int action,KeyEvent event,CallbackInfo info){
        if(action==1&&QuickActionsScreen.shortcut(event))info.cancel();
    }
}
