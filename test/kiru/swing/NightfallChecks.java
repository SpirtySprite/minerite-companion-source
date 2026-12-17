package kiru.swing;

import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

public final class NightfallChecks {
    private static final PackType CLIENT = PackType.CLIENT_RESOURCES;
    private static final Identifier MODEL = Identifier.parse("minerite:models/minerais/astral_ore.json");
    private static final Identifier ORE = Identifier.parse("minerite:textures/items/astral_ore.png");
    private static final Identifier DEBRIS = Identifier.parse("minerite:textures/items/ancient_debris_ultime_top.png");
    private static final Identifier WALL = Identifier.parse("minecraft:textures/block/stone.png");
    private static final Identifier INGOT = Identifier.parse("minerite:textures/items/astral_ingot.png");
    private static final Identifier ICON = Identifier.parse("nexo:textures/atlas/item/minerite/items/astral_ore.png");
    private static final Identifier NEW = Identifier.parse("minerite:textures/items/new_ore.png");

    public static void main(String[] args) {
        var local = new Pack(NightfallResources.PACK_ID, PackSource.DEFAULT, Set.of(ORE, DEBRIS, WALL, INGOT, ICON));
        var all = Set.of(ORE, ORE.withSuffix(".mcmeta"), DEBRIS, WALL, INGOT, ICON, MODEL, NEW);
        var preload = new Pack("vector/minerite/abc", PackSource.BUILT_IN, all);
        var server = new Pack("server/1", PackSource.SERVER, all);
        var other = new Pack("server/2", PackSource.SERVER, Set.of(ORE, WALL));
        var disabled = List.<PackResources>of(server);
        var unaffected = List.<PackResources>of(preload, local, other);
        var selected = List.<PackResources>of(local, preload, server);
        require(NightfallResources.apply(disabled, CLIENT) == disabled, "Changed a disabled stack");
        require(NightfallResources.apply(unaffected, CLIENT) == unaffected, "Changed unrelated or lower packs");
        require(NightfallResources.apply(selected, PackType.SERVER_DATA) == selected, "Changed server data");
        var result = NightfallResources.apply(selected, CLIENT);
        require(result.getFirst() == local && result.size() == selected.size(), "Changed pack selection");
        require(NightfallResources.apply(result, CLIENT) == result, "Double wrapping");
        for (int i = 1; i < result.size(); i++) {
            var upper = result.get(i);
            require(upper.location() == selected.get(i).location(), "Changed pack identity");
            var seen = new HashSet<Identifier>();
            for (var ns : upper.getNamespaces(CLIENT))
                upper.listResources(CLIENT, ns, "", (id, stream) -> seen.add(id));
            require(seen.equals(Set.of(INGOT, ICON, MODEL, NEW)), "Unexpected atlas contents " + seen);
            for (var id : all) {
                require((upper.getResource(CLIENT, id) != null) == seen.contains(id), "Lookup mismatch " + id);
                require(upper.getResource(PackType.SERVER_DATA, id) != null, "Filtered data " + id);
            }
        }
        System.out.println("NIGHTFALL_CHECKS_PASSED selection, pack identity, ores, animations, walls and inventory");
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }

    private record Pack(PackLocationInfo location, Set<Identifier> files) implements PackResources {
        Pack(String name, PackSource source, Set<Identifier> files) {
            this(new PackLocationInfo(name, Component.literal(name), source, Optional.empty()), files);
        }
        @Override public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
            return files.contains(id) ? InputStream::nullInputStream : null;
        }
        @Override public void listResources(PackType type, String ns, String path, ResourceOutput output) {
            for (var id : files) if (ns.equals(id.getNamespace()) && id.getPath().startsWith(path))
                output.accept(id, getResource(type, id));
        }
        @Override public Set<String> getNamespaces(PackType type) { return Set.of("minerite", "minecraft", "nexo"); }
        @Override public IoSupplier<InputStream> getRootResource(String... paths) { return null; }
        @Override public <T> T getMetadataSection(MetadataSectionType<T> type) { return null; }
        @Override public void close() {}
    }
}
