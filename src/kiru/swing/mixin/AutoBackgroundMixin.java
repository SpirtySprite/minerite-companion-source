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
    @org.spongepowered.asm.mixin.Shadow private int rightClickDelay;
    @org.spongepowered.asm.mixin.Shadow private void startUseItem(){throw new AssertionError();}
    @org.spongepowered.asm.mixin.Shadow private int missTime;
    @org.spongepowered.asm.mixin.Shadow private void continueAttack(boolean held){throw new AssertionError();}
    @Inject(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/Gui;overlay()Lnet/minecraft/client/gui/screens/Overlay;",ordinal=0))
    private void kiru$maintainMining(CallbackInfo callback){
        var mc=(Minecraft)(Object)this;
        if(mc.gameMode==null||mc.isPaused())return;
        if (kiru.swing.modules.OreSweep.driving()) {
            // With a screen open Minecraft sets missTime to 10000 and skips handleKeybinds.
            // Use the freshly picked block here only for that path. Never synthesize GUI clicks.
            if (kiru.swing.MinecraftTarget.ORIGINAL_INPUT) missTime = 0;
            if (rightClickDelay <= 0 && kiru.swing.modules.OreSweep.castReady()) startUseItem();
            if (mc.gui.screen() != null) continueAttack(kiru.swing.modules.OreSweep.shouldMine());
            return;
        }
        if(!kiru.swing.modules.AutoMining.optimising())return;
        boolean mining=kiru.swing.modules.AutoMining.mining();
        if (kiru.swing.MinecraftTarget.ORIGINAL_INPUT && (mining || mc.gui.screen() != null)) missTime = 0;
        if(mc.gui.screen()!=null)continueAttack(mining);
    }

    @org.spongepowered.asm.mixin.injection.ModifyArg(method="handleKeybinds",
        at=@At(value="INVOKE",target="Lnet/minecraft/client/Minecraft;continueAttack(Z)V"),index=0)
    private boolean kiru$sweepAttack(boolean held) {
        return kiru.swing.modules.OreSweep.driving() ? kiru.swing.modules.OreSweep.shouldMine() : held;
    }

    @Inject(method = "pauseIfInactive", at = @At("HEAD"), cancellable = true)
    private void kiru$keepAutoMiningRunning(CallbackInfo callback) {
        if (kiru.swing.modules.AutoMining.active() || kiru.swing.modules.AutoTnt.active() || kiru.swing.modules.OreSweep.active()) { callback.cancel(); }
    }


    @Redirect(method = "handleKeybinds", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;isMouseGrabbed()Z"))
    private boolean kiru$backgroundAttack(MouseHandler mouse) {
        return mouse.isMouseGrabbed() || kiru.swing.modules.AutoMining.mining();
    }
}
