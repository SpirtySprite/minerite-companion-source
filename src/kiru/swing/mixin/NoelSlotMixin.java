package kiru.swing.mixin;

import kiru.swing.modules.NoelRedeem;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=MultiPlayerGameMode.class,remap=false)
public abstract class NoelSlotMixin {
    @Inject(method="handleContainerInput",at=@At("HEAD"))
    private void companion$calendar(int id,int slot,int button,ContainerInput input,Player player,CallbackInfo ci){
        if(button==0&&input==ContainerInput.PICKUP)NoelRedeem.clicked(player,id,slot);
    }
}
