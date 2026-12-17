package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import kiru.swing.appearance.TransparentPixels;
import net.minecraft.client.renderer.texture.MipmapGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value=MipmapGenerator.class,remap=false)
public abstract class SpritePreparationMixin {
    @WrapOperation(method="generateMipLevels", require=0,
        at=@At(value="INVOKE",target="Lcom/mojang/blaze3d/platform/TextureUtil;solidify(Lcom/mojang/blaze3d/platform/NativeImage;)V"))
    private static void vector$solidify(NativeImage image, Operation<Void> original) {
        if (image.format() == NativeImage.Format.RGBA && !image.isClosed()
                && (long) image.getWidth() * image.getHeight() >= 16384) {
            TransparentPixels.fill(image);
        } else original.call(image);
    }
}
