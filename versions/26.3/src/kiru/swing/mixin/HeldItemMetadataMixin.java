package kiru.swing.mixin;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.component.DataComponentType;
import java.util.Objects;
import java.util.stream.Stream;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=net.minecraft.client.player.FirstPersonHandsAndItems.class,remap=false)
public abstract class HeldItemMetadataMixin {
    @Unique private int kiru$previousSlot = -1;
    @Unique private boolean kiru$sameSlot;

    @Inject(method = "tick", at = @At("HEAD"))
    private void kiru$trackSlot(CallbackInfo callback) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            kiru$previousSlot = -1;
            kiru$sameSlot = false;
            return;
        }
        int slot = player.getInventory().getSelectedSlot();
        kiru$sameSlot = slot == kiru$previousSlot;
        kiru$previousSlot = slot;
    }

    @Inject(method = "shouldInstantlyReplaceVisibleItem", at = @At("HEAD"), cancellable = true)
    private void kiru$skipMetadataDip(ItemStack previous, ItemStack updated, net.minecraft.client.player.LocalPlayer player, CallbackInfoReturnable<Boolean> callback) {
        if (!kiru$sameSlot || previous.isEmpty() || updated.isEmpty()) { return; }
        if (ItemStack.isSameItem(previous, updated) && previous.getCount() == updated.getCount()
                && Stream.concat(previous.getComponents().keySet().stream(), updated.getComponents().keySet().stream())
                .allMatch(component -> kiru$isMetadata(component) || Objects.equals(previous.get(component), updated.get(component)))) {
            callback.setReturnValue(true);
        }
    }

    @Unique
    private static boolean kiru$isMetadata(DataComponentType<?> component) {
        return component == DataComponents.LORE || component == DataComponents.CUSTOM_NAME
                || component == DataComponents.ITEM_NAME || component == DataComponents.CUSTOM_DATA
                || component == DataComponents.DAMAGE || component == DataComponents.REPAIR_COST;
    }

}
