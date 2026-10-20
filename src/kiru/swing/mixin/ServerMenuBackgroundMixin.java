package kiru.swing.mixin;

import kiru.swing.menus.StyledMenuAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ContainerScreen.class,remap=false)
public abstract class ServerMenuBackgroundMixin {
    @Inject(method="extractBackground",at=@At("HEAD"),cancellable=true)
    private void kiru$background(GuiGraphicsExtractor g,int mx,int my,float dt,CallbackInfo ci){
        if(((StyledMenuAccess)this).kiru$styledActive())ci.cancel();
    }
}
