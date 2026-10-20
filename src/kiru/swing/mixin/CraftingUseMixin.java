package kiru.swing.mixin;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=MultiPlayerGameMode.class,remap=false)
public abstract class CraftingUseMixin {
    @Inject(method="useItemOn",at=@At("HEAD"))private void kiru$storageUse(LocalPlayer player,InteractionHand hand,BlockHitResult hit,CallbackInfoReturnable<InteractionResult> ci){kiru.swing.craft.CraftingTracker.use(hit.getBlockPos(),player.getItemInHand(hand));}
    @Inject(method="useItem",at=@At("HEAD"))private void kiru$heldStorageUse(net.minecraft.world.entity.player.Player player,InteractionHand hand,CallbackInfoReturnable<InteractionResult> ci){kiru.swing.craft.CraftingTracker.heldUse(player.getItemInHand(hand));}

}
