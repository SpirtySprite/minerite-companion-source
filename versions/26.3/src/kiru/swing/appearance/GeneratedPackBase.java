package kiru.swing.appearance;
import net.minecraft.server.packs.*;
public abstract class GeneratedPackBase implements PackResources {
 private final PackLocationInfo location;
 protected GeneratedPackBase(PackLocationInfo location){this.location=location;}
 @Override public PackLocationInfo location(){return location;}
 @Override public <T> T getMetadataSection(net.minecraft.server.packs.metadata.MetadataSectionType<T> type){return null;}
}
