package kiru.swing.mixin;

import java.util.ArrayList;
import java.util.List;
import kiru.swing.appearance.CompactAtlas;
import net.minecraft.client.renderer.texture.Stitcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value=Stitcher.class,remap=false)
public abstract class ItemAtlasMixin<T extends Stitcher.Entry> {
    @Shadow @Final private int mipLevel;
    @Shadow @Final private int padding;
    @Shadow private int storageX;
    @Shadow private int storageY;
    @Shadow public abstract void gatherSprites(Stitcher.SpriteLoader<T> loader);
    @Unique private List<CompactAtlas.Placement<T>> vector$layout;

    @Inject(method="stitch",at=@At("RETURN"))
    private void vector$compact(CallbackInfo ci){
        int size=CompactAtlas.SIZE;
        if(mipLevel!=0||storageX<size||storageY<size||(long)storageX*storageY<=(long)size*size)return;
        // Only consider atlases containing our large tools. Use the actual stitcher's padding and entries.
        var sprites=new ArrayList<T>();
        gatherSprites((sprite,x,y,pad)->sprites.add(sprite));
        if(sprites.stream().noneMatch(s->s.name().getNamespace().equals("kiru_library")))return;
        var packed=CompactAtlas.pack(sprites,padding);
        if(packed.isEmpty())return;
        vector$layout=packed;
        storageX=size;
        storageY=size;
    }

    @Inject(method="gatherSprites",at=@At("HEAD"),cancellable=true)
    private void vector$positions(Stitcher.SpriteLoader<T> loader,CallbackInfo ci){
        if(vector$layout==null)return;
        for(var p:vector$layout)loader.load(p.sprite(),p.x(),p.y(),padding);
        ci.cancel();
    }
}
