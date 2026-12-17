package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.CompletableFuture;
import kiru.swing.imports.ImportSnapshots;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=KeyboardHandler.class,remap=false)
public abstract class ImportRefreshMixin {
    @WrapOperation(method="handleDebugKeys", at=@At(value="INVOKE",
        target="Lnet/minecraft/client/Minecraft;reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> vector$rescanImports(Minecraft mc, Operation<CompletableFuture<Void>> original) {
        return ImportSnapshots.refresh().thenComposeAsync(snapshot -> original.call(mc), mc);
    }
}
