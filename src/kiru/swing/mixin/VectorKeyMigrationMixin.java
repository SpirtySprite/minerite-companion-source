package kiru.swing.mixin;

import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Options.class, remap = false)
public abstract class VectorKeyMigrationMixin {
    // Import old bindings in memory before vanilla reads the key mappings.
    @Inject(method = "dataFix", at = @At("RETURN"))
    private void vector$importBindings(CompoundTag input, CallbackInfoReturnable<CompoundTag> ci) {
        CompoundTag options = ci.getReturnValue();
        String prefix = "key_key.kiru.";
        for (String key : List.copyOf(options.keySet())) {
            if (!key.startsWith(prefix)) continue;
            String next = "key_key.vector." + key.substring(prefix.length());
            if (!options.contains(next)) {
                options.getString(key).ifPresent(value -> options.putString(next, value));
            }
        }
    }
}
