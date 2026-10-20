package kiru.swing.mixin;
import kiru.swing.front.*;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
@Mixin(value=Gui.class,remap=false)
public abstract class CompanionBrowserMixin {
    @ModifyVariable(method="setScreen",at=@At("HEAD"),argsOnly=true)
    private Screen minerite$browser(Screen screen){
        if(CompanionServersScreen.vanillaNext){CompanionServersScreen.vanillaNext=false;return screen;}
        if((kiru.swing.modules.RemoteModules.allowed("frontmenus")&&FrontSettings.get().enabled)&&screen!=null&&screen.getClass()==JoinMultiplayerScreen.class)
            return new CompanionServersScreen(((MultiplayerParentAccessor)screen).minerite$parent());
        return screen;
    }
}
