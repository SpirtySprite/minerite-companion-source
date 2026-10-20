package kiru.swing.mixin;

import java.util.concurrent.CompletableFuture;
import net.minecraft.client.GameLoadCookie;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class ShutdownResourceReloadMixin {
    @Unique private boolean kiru$closing;

    @Inject(method="exitWorldAndClose",at=@At("HEAD"))
    private void kiru$beginClose(CallbackInfo ci){kiru$closing=true;}

    @Inject(method="reloadResourcePacks(ZLnet/minecraft/client/GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;",at=@At("HEAD"),cancellable=true)
    private void kiru$skipShutdownReload(boolean recovery,GameLoadCookie cookie,CallbackInfoReturnable<CompletableFuture<Void>> cir){
        if(kiru$closing)cir.setReturnValue(CompletableFuture.completedFuture(null));
    }
}
