package kiru.swing.appearance;

import kiru.swing.ui.ClientBrand;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.resources.Identifier;

import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

public final class OreAppearancePack extends GeneratedPackBase {
    public static final String ID = "kiru/ore-appearance";
    private record File(Identifier id, byte[] bytes) implements IoSupplier<InputStream> {
        @Override public InputStream get() { return new ByteArrayInputStream(bytes); }
    }
    private final Map<Identifier, File> resources = new HashMap<>();
    private final Map<String, List<File>> directories = new HashMap<>();
    private final Set<String> namespaces;
    public OreAppearancePack(Map<String, byte[]> resources) {
        this(ID, "Apparence des minerais · " + ClientBrand.name(), resources);
    }
    public OreAppearancePack(String id, String title, Map<String, byte[]> resources) {
        super(new PackLocationInfo(id, kiru.swing.i18n.FrenchUI.component(title), PackSource.BUILT_IN, Optional.empty()));
        var names = new HashSet<String>();
        resources.forEach((name, bytes) -> {
            var key = Identifier.parse(name);
            var file = new File(key, java.util.Objects.requireNonNull(bytes));
            if (this.resources.putIfAbsent(key, file) != null) throw new IllegalStateException("Duplicate: " + name);
            names.add(key.getNamespace());
            int slash = key.getPath().indexOf('/');
            if (slash >= 0) {
                String folder = key.getNamespace() + "/" + key.getPath().substring(0, slash);
                directories.computeIfAbsent(folder, k -> new ArrayList<>()).add(file);
            }
        });
        namespaces = Set.copyOf(names);
    }
    public static List<PackResources> append(List<PackResources> packs, PackType type) {
        if (type != PackType.CLIENT_RESOURCES || packs.isEmpty()) { return packs; }
        var result = OreAppearances.compile(packs);
        if (result.resources().isEmpty()) { return packs; }
        var copy = new java.util.ArrayList<>(packs); copy.add(new OreAppearancePack(result.resources())); return copy;
    }
    @Override public IoSupplier<InputStream> getRootResource(String... path) { return null; }
    @Override public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        return type == PackType.CLIENT_RESOURCES ? resources.get(id) : null;
    }
    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != PackType.CLIENT_RESOURCES) { return; }
        int slash = path.indexOf('/');
        String folder = namespace + "/" + (slash < 0 ? path : path.substring(0, slash));
        var files = directories.get(folder);
        if (files == null) return;
        String prefix = path + "/";
        for (var file : files) {
            if (file.id().getPath().startsWith(prefix)) output.accept(file.id(), file);
        }
    }
    @Override public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? namespaces : Set.of();
    }
    @Override public void close() { }
}
