package kiru.swing;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

/** Leave the Minerite pack in place, letting the selected Nightfall art show through. */
public final class NightfallResources implements PackResources {
    static final String PACK_ID = "file/Vector Nightfall 32x - Minerite 26.2.zip";
    private static final PackType CLIENT = PackType.CLIENT_RESOURCES;
    private static final Identifier MODEL = Identifier.parse("minerite:models/minerais/astral_ore.json");
    private static final Identifier SPRITE = Identifier.parse("minerite:textures/items/astral_ore.png");
    private static final Pattern ORE = Pattern.compile(
        "textures/items/(?:[a-z0-9_]+_ore|ancient_debris_[a-z0-9_]+_(?:side|top))\\.png");

    private final PackResources server;
    private final Set<Identifier> local;

    private NightfallResources(PackResources server, Set<Identifier> local) {
        this.server = server;
        this.local = local;
    }

    public static List<PackResources> apply(List<PackResources> packs, PackType type) {
        if (type != CLIENT) return packs;
        int selected = packs.size() - 1;
        while (selected >= 0 && !PACK_ID.equals(packs.get(selected).packId())) selected--;
        if (selected < 0) return packs;

        ArrayList<PackResources> result = null;
        Set<Identifier> art = null;
        for (int i = selected + 1; i < packs.size(); i++) {
            var upper = packs.get(i);
            if (!upper.packId().startsWith(MineritePack.PREFIX) && upper.location().source() != PackSource.SERVER)
                continue;
            // A legacy helper may already have hidden the sprite before the manager opens.
            if (upper.getResource(CLIENT, MODEL) == null || upper.getResource(CLIENT, SPRITE) == null) continue;
            if (result == null) {
                art = artwork(packs.get(selected));
                if (art.isEmpty()) return packs;
                result = new ArrayList<>(packs);
            }
            result.set(i, new NightfallResources(upper, art));
        }
        return result == null ? packs : List.copyOf(result);
    }

    private static Set<Identifier> artwork(PackResources pack) {
        var files = new HashSet<Identifier>();
        // Minerite stores world ores alongside ingots and fragments in textures/items.
        pack.listResources(CLIENT, "minerite", "textures/items", (id, stream) -> {
            if (ORE.matcher(id.getPath()).matches()) addSprite(files, id);
        });
        pack.listResources(CLIENT, "minecraft", "textures/block", (id, stream) -> {
            if (id.getPath().endsWith(".png")) addSprite(files, id);
        });
        return Set.copyOf(files);
    }

    private static void addSprite(Set<Identifier> files, Identifier png) {
        files.add(png);
        // A static local PNG must not inherit the server's frame layout.
        files.add(png.withSuffix(".mcmeta"));
    }

    @Override public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        return type == CLIENT && local.contains(id) ? null : server.getResource(type, id);
    }

    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != CLIENT || (!path.isEmpty() && !path.startsWith("textures"))) {
            server.listResources(type, namespace, path, output);
            return;
        }
        server.listResources(type, namespace, path, (id, stream) -> {
            if (!local.contains(id)) output.accept(id, stream);
        });
    }

    @Override public IoSupplier<InputStream> getRootResource(String... paths) { return server.getRootResource(paths); }
    @Override public Set<String> getNamespaces(PackType type) { return server.getNamespaces(type); }
    @Override public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
        return server.getMetadataSection(type);
    }
    @Override public PackLocationInfo location() { return server.location(); }
    @Override public void close() { server.close(); }
}
