package kiru.swing.mixin;

import java.util.List;
import kiru.swing.NightfallResources;
import kiru.swing.appearance.OreAppearancePack;
import kiru.swing.imports.LocalPickaxeImports;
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
        var base = NightfallResources.apply(packs, type);
        return OreAppearancePack.append(LocalPickaxeImports.append(base, type), type);
    }
}
