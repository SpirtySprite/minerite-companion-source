package kiru.swing.mixin;

import java.util.List;
import kiru.swing.appearance.OreAppearancePack;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = MultiPackResourceManager.class, remap = false)
public abstract class OreAppearanceResourcesMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true)
    private static List<PackResources> kiru$localAppearance(List<PackResources> packs, PackType type, List<PackResources> original) {
        return OreAppearancePack.append(kiru.swing.imports.LocalPickaxeImports.append(packs, type), type);
    }
}
