package kiru.swing.mixin;

import kiru.swing.cosmetics.CosmeticLayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=LivingEntityRenderer.class,remap=false)
public abstract class LocalCosmeticLayerMixin {
    @Shadow protected abstract boolean addLayer(RenderLayer<?,?> layer);
    @Inject(method="<init>",at=@At("TAIL"))
    private void companion$cosmetics(CallbackInfo callback){
        if((Object)this instanceof AvatarRenderer<?> avatar)addLayer(new CosmeticLayer(avatar));
    }
}
