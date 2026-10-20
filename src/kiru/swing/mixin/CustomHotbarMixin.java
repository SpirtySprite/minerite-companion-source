package kiru.swing.mixin;

import kiru.swing.hud.CustomHotbar;
import kiru.swing.hud.PlayUiSettings;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=Hud.class,remap=false)
public abstract class CustomHotbarMixin {
    @Shadow private void extractSlot(GuiGraphicsExtractor g,int x,int y,DeltaTracker dt,Player p,ItemStack stack,int seed){throw new AssertionError();}
    @Inject(method="extractItemHotbar",at=@At("HEAD"),cancellable=true)
    private void companion$hotbar(GuiGraphicsExtractor g,DeltaTracker dt,CallbackInfo ci){if(CustomHotbar.draw(g,dt,this::extractSlot))ci.cancel();}
    @Redirect(method="extractSlot",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/GuiGraphicsExtractor;itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V"))
    private void companion$counts(GuiGraphicsExtractor g,Font font,ItemStack stack,int x,int y){
        if(CustomHotbar.drawing&&!PlayUiSettings.get().hotbarCounts)g.itemDecorations(font,stack,x,y,"");else g.itemDecorations(font,stack,x,y);
    }
}
