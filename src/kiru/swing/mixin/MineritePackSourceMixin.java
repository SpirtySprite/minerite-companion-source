package kiru.swing.mixin;

import java.util.ArrayList;
import kiru.swing.MineritePack;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.resources.server.DownloadedPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.RepositorySource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=DownloadedPackSource.class,remap=false)
public abstract class MineritePackSourceMixin {
    @Inject(method="createRepositorySource",at=@At("RETURN"),cancellable=true)
    private void companion$preload(CallbackInfoReturnable<RepositorySource> result){
        var vanilla=result.getReturnValue();
        var downloads=FabricLoader.getInstance().getGameDir().resolve("downloads");
        result.setReturnValue(output->{
            var active=new ArrayList<Pack>();
            vanilla.loadPacks(active::add);
            // Never layer an old copy underneath a live server update.
            if(active.isEmpty())MineritePack.preload(downloads,output);
            else active.forEach(output);
        });
    }
}
