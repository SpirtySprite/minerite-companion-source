package kiru.swing.mixin;

import kiru.swing.modules.JoinScreenGuard;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=MultiPlayerGameMode.class,remap=false)
public abstract class SignInteractionMixin {
    @Inject(method="useItemOn",at=@At("HEAD"))
    private void vector$usedBlock(LocalPlayer player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> ci) {
        if(!JoinScreenGuard.ACTIVE.active())return;
        var pos=hit.getBlockPos();
        JoinScreenGuard.ACTIVE.useBlock(pos.asLong(),pos.relative(hit.getDirection()).asLong(),System.nanoTime());
    }

    @Inject(method="handleContainerInput",at=@At("HEAD"))
    private void vector$menuPrompt(int id,int slot,int button,ContainerInput input,Player player,CallbackInfo ci) {
        if(id!=0 && slot>=0 && player.containerMenu.containerId==id)JoinScreenGuard.ACTIVE.request(System.nanoTime());
    }
}
