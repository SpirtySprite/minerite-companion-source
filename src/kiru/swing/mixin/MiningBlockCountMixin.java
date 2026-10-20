package kiru.swing.mixin;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=ClientLevel.class,remap=false)
public abstract class MiningBlockCountMixin {
    @Inject(method="setServerVerifiedBlockState",at=@At("HEAD"))
    private void kiru$observedBlock(BlockPos pos,BlockState state,int flags,CallbackInfo ci){kiru.swing.stats.MiningStats.blockUpdate((ClientLevel)(Object)this,pos,state);kiru.swing.craft.CraftingTracker.blockUpdate((ClientLevel)(Object)this,pos,state);}
}
