package kiru.swing.mixin;

import kiru.swing.stats.MiningStats;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Minecraft.class, remap = false)
public abstract class MiningStatsMixin {
    @Inject(method = "tick", at = @At("HEAD"))
    private void kiru$autoInputs(CallbackInfo callback) { kiru.swing.modules.AutoTnt.tick();kiru.swing.modules.CameraLock.tick();kiru.swing.modules.AutoMining.tick();kiru.swing.modules.SmartMining.tick(); }

    @Inject(method = "tick", at = @At("RETURN"))
    private void kiru$statsTick(CallbackInfo callback) { kiru.swing.modules.SmartMining.finishTick();MiningStats.tick(); kiru.swing.alerts.OreAlerts.tick(); kiru.swing.hud.HudLayout.tick(); kiru.swing.modules.ModuleHub.tick(); }

    @Inject(method = "close", at = @At("HEAD"))
    private void kiru$statsShutdown(CallbackInfo callback) { kiru.swing.addons.AddonManager.shutdown(); MiningStats.shutdown(); kiru.swing.craft.CraftingTracker.shutdown(); }
}
