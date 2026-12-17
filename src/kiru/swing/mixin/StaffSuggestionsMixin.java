package kiru.swing.mixin;

import kiru.swing.modules.StaffWatch;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ClientPacketListener.class,remap=false)
public abstract class StaffSuggestionsMixin {
    // At RETURN vanilla has dispatched to the client thread and handled its own request IDs.
    @Inject(method="handleCommandSuggestions", at=@At("RETURN"))
    private void vector$staffSuggestions(ClientboundCommandSuggestionsPacket packet, CallbackInfo ci) {
        StaffWatch.suggestions((ClientPacketListener)(Object)this,packet);
    }
}
