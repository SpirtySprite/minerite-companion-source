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
    @Inject(method="setServerVerifiedBlockState",at=@At("RETURN"))
    private void companion$appliedBlock(BlockPos pos,BlockState state,int flags,CallbackInfo ci){kiru.swing.hud.MiningRateHud.applied((ClientLevel)(Object)this,pos);}
    @Inject(method="syncBlockState",at=@At("RETURN"))
    private void companion$appliedPrediction(BlockPos pos,BlockState state,net.minecraft.world.phys.Vec3 playerPosition,CallbackInfo ci){kiru.swing.hud.MiningRateHud.applied((ClientLevel)(Object)this,pos);}
    @Inject(method="syncBlockState",at=@At("HEAD"))
    private void companion$confirmedPrediction(BlockPos pos,BlockState state,net.minecraft.world.phys.Vec3 playerPosition,CallbackInfo ci){
        var level=(ClientLevel)(Object)this;
        kiru.swing.hud.MiningRateHud.update(level,pos,state);
        kiru.swing.modules.mining.MiningFeedback.update(level,pos,state);
        kiru.swing.modules.OreSweep.update(level,pos,state);
    }
    @Inject(method="setServerVerifiedBlockState",at=@At("HEAD"))
    private void kiru$observedBlock(BlockPos pos,BlockState state,int flags,CallbackInfo ci){kiru.swing.hud.MiningRateHud.update((ClientLevel)(Object)this,pos,state);kiru.swing.modules.mining.MiningFeedback.update((ClientLevel)(Object)this,pos,state);kiru.swing.modules.OreSweep.update((ClientLevel)(Object)this,pos,state);kiru.swing.stats.MiningStats.blockUpdate((ClientLevel)(Object)this,pos,state);kiru.swing.craft.CraftingTracker.blockUpdate((ClientLevel)(Object)this,pos,state);}
}
