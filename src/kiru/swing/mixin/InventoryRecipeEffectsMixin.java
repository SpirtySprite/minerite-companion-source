package kiru.swing.mixin;

import kiru.swing.menus.InventoryRecipes;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value=EffectsInInventory.class,remap=false)
public abstract class InventoryRecipeEffectsMixin {
    @Shadow @Final private AbstractContainerScreen<?> screen;

    @ModifyArg(method="extractRenderState",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/screens/inventory/EffectsInInventory;extractEffects(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Ljava/util/Collection;IIIII)V"),index=6)
    private int companion$fitRecipeSidebar(int nativeWidth){
        if(screen instanceof InventoryRecipes.Host host&&host.companionRecipeBrowser()!=null)
            return host.companionRecipeBrowser().effectWidth(nativeWidth);
        return nativeWidth;
    }
}
