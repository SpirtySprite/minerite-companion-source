package kiru.swing.mixin;
import kiru.swing.craft.CraftingTracker;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(value=ClientPacketListener.class,remap=false)
public abstract class CraftingStorageMixin {
    @Inject(method="sendCommand",at=@At("HEAD"))private void kiru$ecCommand(String command,CallbackInfo ci){kiru.swing.modules.NoelCalendar.command(command);CraftingTracker.command(command);kiru.swing.menus.ServerMenus.command(command);}
    @Inject(method="handleContainerContent",at=@At("RETURN"))private void kiru$content(ClientboundContainerSetContentPacket packet,CallbackInfo ci){CraftingTracker.contents(packet.containerId(),true);kiru.swing.menus.ServerMenus.contents(packet.containerId());}
    @Inject(method="handleContainerSetSlot",at=@At("RETURN"))private void kiru$slot(ClientboundContainerSetSlotPacket packet,CallbackInfo ci){CraftingTracker.contents(packet.getContainerId(),false);kiru.swing.menus.ServerMenus.slotContents(packet.getContainerId());}
}
