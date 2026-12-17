package kiru.swing;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Sodium replaces prepareChunkRenders entirely. Never install vanilla chunk hooks on that renderer. */
public final class RenderCompatibility implements IMixinConfigPlugin {
    @Override public boolean shouldApplyMixin(String target,String mixin) {
        return switch (mixin) {
            case "kiru.swing.mixin.ChunkPreparationMixin", "kiru.swing.mixin.ChunkViewMixin" ->
                !FabricLoader.getInstance().isModLoaded("sodium");
            default -> true;
        };
    }
    @Override public void onLoad(String name){}
    @Override public String getRefMapperConfig(){return null;}
    @Override public void acceptTargets(Set<String> own,Set<String> others){}
    @Override public List<String> getMixins(){return null;}
    @Override public void preApply(String target,ClassNode node,String mixin,IMixinInfo info){}
    @Override public void postApply(String target,ClassNode node,String mixin,IMixinInfo info){}
}
