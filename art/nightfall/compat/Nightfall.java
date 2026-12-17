package vector.nightfall;

import java.io.*;
import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.*;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

/** A view of the existing Minerite pack. Keep its identity, order, metadata and lifetime.
 * Only duplicate PNGs and their matching metadata are resolved from the user's local stack.
 * In particular, never mask server models, items, fonts, atlases, or a new type of ore.
 */
public final class Nightfall implements PackResources {
    private static final PackType CLIENT = PackType.CLIENT_RESOURCES;
    private static final String ZIP = "file/Vector Nightfall 32x - Minerite 26.2.zip";
    private final PackResources server;
    private final Set<Identifier> local;

    private Nightfall(PackResources server, Set<Identifier> local) {
        this.server = server;
        this.local = local;
    }

    private static boolean minerite(PackResources pack) {
        if (!pack.packId().startsWith("vector/minerite/") && pack.location().source() != PackSource.SERVER)
            return false;
        return pack.getResource(CLIENT, Identifier.parse("minerite:models/minerais/astral_ore.json")) != null
            && pack.getResource(CLIENT, Identifier.parse("minerite:textures/items/astral_ore.png")) != null;
    }

    public static List<PackResources> apply(List<PackResources> opened) {
        int selected = -1;
        for (int i = 0; i < opened.size(); ++i)
            if (opened.get(i).packId().equals(ZIP)) selected = i;
        if (selected < 0 || selected == opened.size()-1) return opened;
        var pack = opened.get(selected);
        var out = new ArrayList<>(opened);
        Set<Identifier> local = null;
        for (int i = selected + 1; i < out.size(); ++i) {
            var upper = out.get(i);
            if (!minerite(upper) || upper instanceof Nightfall) continue;
            if (local == null) {
                var files = new HashSet<Identifier>();
                // The build emits an exact allowlist from the artwork, without server assets.
                try (var in = Nightfall.class.getResourceAsStream("/nightfall-textures.txt")) {
                    if (in == null) return opened;
                    for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().toList()) {
                        var id = Identifier.parse(line);
                        if (!id.getPath().startsWith("textures/") || !id.getPath().endsWith(".png")) continue;
                        if (pack.getResource(CLIENT,id) == null || upper.getResource(CLIENT,id) == null) continue;
                        files.add(id);
                        files.add(Identifier.parse(line+".mcmeta"));
                    }
                } catch (IOException ex) {
                    System.getLogger("Nightfall").log(System.Logger.Level.WARNING, "Could not read pack texture list", ex);
                    return opened;
                }
                if (files.isEmpty()) return opened;
                local = Set.copyOf(files);
            }
            out.set(i, new Nightfall(upper,local));
        }
        return local == null ? opened : List.copyOf(out);
    }
    @Override public IoSupplier<InputStream> getRootResource(String... paths) { return server.getRootResource(paths); }
    @Override public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        return type==CLIENT && local.contains(id) ? null : server.getResource(type,id);
    }
    @Override public void listResources(PackType type, String ns, String path, ResourceOutput output) {
        if (type != CLIENT || !path.startsWith("textures") && !path.isEmpty()) {
            server.listResources(type,ns,path,output);
            return;
        }
        server.listResources(type,ns,path,(id,input) -> {
            if (!local.contains(id)) output.accept(id,input);
        });
    }
    @Override public Set<String> getNamespaces(PackType type) { return server.getNamespaces(type); }
    @Override public <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException {
        return server.getMetadataSection(type);
    }
    @Override public PackLocationInfo location() { return server.location(); }
    @Override public void close() { server.close(); }
}
