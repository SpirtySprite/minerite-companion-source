package kiru.swing.mixin;

import kiru.swing.stats.MiningStats;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = MultiPlayerGameMode.class, remap = false)
public abstract class MiningActivityMixin {
    @Inject(method = {"startDestroyBlock", "continueDestroyBlock"}, at = @At("HEAD"))
    private void kiru$mining(BlockPos position, Direction direction, CallbackInfoReturnable<Boolean> callback) {
        kiru.swing.imports.CisaillePlayback.mining();
        MiningStats.mining();
        MiningStats.attempt(position);
        kiru.swing.hud.MiningRateHud.attempt(position);
        kiru.swing.modules.mining.MiningFeedback.attempt(position);
        kiru.swing.modules.OreSweep.attempt(position);
        kiru.swing.alerts.OreAlerts.mining();
    }
}
