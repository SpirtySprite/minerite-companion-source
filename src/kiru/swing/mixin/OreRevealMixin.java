package kiru.swing.mixin;

import java.util.ArrayDeque;
import java.util.List;
import kiru.swing.alerts.OreAlerts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Level.class, remap = false)
public abstract class OreRevealMixin {
    @Unique private final ArrayDeque<List<OreAlerts.Candidate>> kiru$reveals = new ArrayDeque<>();

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"))
    private void kiru$beforeBlock(BlockPos position, BlockState state, int flags, int recursion, CallbackInfoReturnable<Boolean> callback) {
        kiru$reveals.push(OreAlerts.before((Level) (Object) this, position, state));
    }

    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("RETURN"))
    private void kiru$afterBlock(BlockPos position, BlockState state, int flags, int recursion, CallbackInfoReturnable<Boolean> callback) {
        var candidates = kiru$reveals.pop();
        if (callback.getReturnValueZ()) {
            OreAlerts.removed((Level) (Object) this, position, state);
            if (!candidates.isEmpty()) { OreAlerts.after((Level) (Object) this, candidates); }
        }
    }
}
