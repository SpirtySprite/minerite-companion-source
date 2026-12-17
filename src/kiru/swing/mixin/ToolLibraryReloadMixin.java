package kiru.swing.mixin;

import kiru.swing.modules.PickaxeLibrary;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=ReloadableResourceManager.class,remap=false)
public abstract class ToolLibraryReloadMixin {
    @Inject(method="<init>",at=@At("RETURN"))
    private void vector$tools(PackType type, CallbackInfo ci) {
        if (type == PackType.CLIENT_RESOURCES) {
            var manager = (ReloadableResourceManager)(Object)this;
            manager.registerReloadListener(PickaxeLibrary.listener());
            manager.registerReloadListener(kiru.swing.alerts.BlockCatalog.listener());
        }
    }
}
