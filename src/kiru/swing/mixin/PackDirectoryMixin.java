package kiru.swing.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import kiru.swing.appearance.PackDirectoryIndex;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FilePackResources.class, remap = false)
public abstract class PackDirectoryMixin {
    @Shadow @Final private String prefix;
    @Unique private volatile PackDirectoryIndex vector$assets;

    @Unique
    private PackDirectoryIndex vector$index(ZipFile file, PackType type, Operation<Enumeration<? extends ZipEntry>> original) {
        if (type != PackType.CLIENT_RESOURCES || !PackDirectoryIndex.eligible(file)) return null;
        var result = vector$assets;
        if (result == null || !result.owns(file)) {
            synchronized (this) {
                result = vector$assets;
                if (result == null || !result.owns(file)) {
                    String root = (prefix.isEmpty() ? "" : prefix + "/") + type.getDirectory() + "/";
                    vector$assets = result = new PackDirectoryIndex(file, root, original.call(file));
                }
            }
        }
        return result.available() ? result : null;
    }

    @WrapOperation(method = "listResources", require = 0, at = @At(value = "INVOKE",
        target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> vector$folder(ZipFile file, Operation<Enumeration<? extends ZipEntry>> original,
            @Local(argsOnly = true) PackType type, @Local(argsOnly = true, ordinal = 0) String namespace,
            @Local(argsOnly = true, ordinal = 1) String path) {
        var index = vector$index(file, type, original);
        return index == null ? original.call(file) : index.entries(namespace, path);
    }

    @WrapOperation(method = "getNamespaces", require = 0, at = @At(value = "INVOKE",
        target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;"))
    private Enumeration<? extends ZipEntry> vector$namespaces(ZipFile file, Operation<Enumeration<? extends ZipEntry>> original,
            @Local(argsOnly = true) PackType type) {
        var index = vector$index(file, type, original);
        return index == null ? original.call(file) : index.namespaces();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void vector$clear(CallbackInfo ci) { vector$assets = null; }
}
