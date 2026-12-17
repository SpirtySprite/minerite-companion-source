package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import kiru.swing.hud.CustomHotbar;
import kiru.swing.hud.HotbarModels;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=GuiGraphicsExtractor.class,remap=false)
public abstract class HotbarModelsMixin {
    private static final String ITEM="item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V";

    @Inject(method=ITEM,at=@At("HEAD"),cancellable=true)
    private void vector$reuse(LivingEntity owner, Level level, ItemStack stack, int x, int y, int seed, CallbackInfo ci) {
        if (CustomHotbar.drawing && HotbarModels.reuse((GuiGraphicsExtractor)(Object)this,stack,x,y,seed)) ci.cancel();
    }

    @WrapOperation(method=ITEM,require=0,at=@At(value="INVOKE",
        target="Lnet/minecraft/client/renderer/state/gui/GuiRenderState;addItem(Lnet/minecraft/client/renderer/state/gui/GuiItemRenderState;)V"))
    private void vector$remember(GuiRenderState gui, GuiItemRenderState item, Operation<Void> original,
                                  @Local(argsOnly=true) ItemStack stack, @Local(argsOnly=true,ordinal=2) int seed) {
        if (CustomHotbar.drawing) HotbarModels.remember(item,stack,seed);
        original.call(gui,item);
    }
}
