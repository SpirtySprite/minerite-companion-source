package kiru.swing.mixin;

import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=LanguageManager.class,remap=false)
public abstract class FrenchItemLanguageMixin {
    @Inject(method="onResourceManagerReload",at=@At("RETURN"))
    private void companion$frenchNames(ResourceManager resources,CallbackInfo ci){kiru.swing.i18n.FrenchItemNames.reset();}
}
