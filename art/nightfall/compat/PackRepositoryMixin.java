package vector.nightfall.mixin;

import java.util.List;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vector.nightfall.Nightfall;

@Mixin(value = PackRepository.class, remap = false)
abstract class PackRepositoryMixin {
    @Inject(method = "openAllSelected", at = @At("RETURN"), cancellable = true)
    private void nightfall$selected(CallbackInfoReturnable<List<PackResources>> result) {
        var original = result.getReturnValue();
        var resolved = Nightfall.apply(original);
        if (resolved != original) result.setReturnValue(resolved);
    }
}
