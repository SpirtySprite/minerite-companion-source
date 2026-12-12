package kiru.swing.mixin;

import kiru.swing.stats.MiningStats;
import net.minecraft.network.chat.Component;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Hud.class, remap = false)
public abstract class HudMixin {
    @Inject(method = "setOverlayMessage", at = @At("HEAD"))
    private void kiru$payout(Component message, boolean animate, CallbackInfo callback) {
        kiru.swing.modules.AutoTnt.actionBar(message.getString());
        MiningStats.payout(message.getString());
        kiru.swing.addons.AddonManager.message("actionbar", message.getString());
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void kiru$objectives(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo callback) {
        kiru.swing.hud.HudLayout.draw(graphics, false);
        kiru.swing.addons.AddonHud.draw(graphics);
    }
}
