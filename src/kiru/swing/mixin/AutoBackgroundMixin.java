package kiru.swing.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class AutoBackgroundMixin {
    @org.spongepowered.asm.mixin.Shadow private int missTime;
    @org.spongepowered.asm.mixin.Shadow private void continueAttack(boolean held){throw new AssertionError();}
    @Inject(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;",ordinal=0))
    private void kiru$maintainMining(CallbackInfo callback){
        var mc=(Minecraft)(Object)this;
        if(mc.gameMode==null||mc.isPaused())return;
        if(mc.gui.screen()!=null&&mc.gui.overlay()==null&&kiru.swing.modules.AutoMining.active()){
            missTime=0;
            continueAttack(kiru.swing.modules.AutoMining.mining());
        }else if(kiru.swing.modules.MiningAutomation.mining()){
            missTime=0;
            if(mc.gui.screen()!=null||mc.gui.overlay()!=null){continueAttack(true);}
        }
    }

    @Inject(method = "pauseIfInactive", at = @At("HEAD"), cancellable = true)
    private void kiru$keepAutoMiningRunning(CallbackInfo callback) {
        if (kiru.swing.modules.MiningAutomation.active()) { callback.cancel(); }
    }


    @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;isMouseGrabbed()Z"))
    private boolean kiru$backgroundAttack(MouseHandler mouse) {
        return mouse.isMouseGrabbed() || kiru.swing.modules.MiningAutomation.mining();
    }
}
