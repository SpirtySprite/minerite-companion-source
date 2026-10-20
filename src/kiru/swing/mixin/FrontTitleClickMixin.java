package kiru.swing.mixin;
import kiru.swing.front.FrontSettings;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
@Mixin(value=TitleScreen.class,remap=false)
public abstract class FrontTitleClickMixin extends Screen {
    protected FrontTitleClickMixin(Component title){super(title);}
    @Inject(method="mouseClicked",at=@At("HEAD"),cancellable=true)
    private void minerite$click(MouseButtonEvent event,boolean twice,CallbackInfoReturnable<Boolean> ci){
        if((kiru.swing.modules.RemoteModules.allowed("frontmenus")&&FrontSettings.get().enabled)&&((Object)this).getClass()==TitleScreen.class)ci.setReturnValue(super.mouseClicked(event,twice));
    }
}
