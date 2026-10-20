package kiru.swing.mixin;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(value=JoinMultiplayerScreen.class,remap=false)
public interface MultiplayerParentAccessor {@Accessor("lastScreen") Screen minerite$parent();}
