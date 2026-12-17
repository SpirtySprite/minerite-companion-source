package kiru.swing.mixin;

import kiru.swing.modules.AutoMining;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.KeyboardInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=KeyboardInput.class,remap=false)
public abstract class TunnelMenuInputMixin {
    @Redirect(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean companion$sampleMovement(KeyMapping key){
        if (kiru.swing.modules.OreSweep.driving()) return kiru.swing.modules.OreSweep.movement(key);
        return !kiru.swing.modules.AutoTnt.active() && AutoMining.menuMovement(key);
    }
}
