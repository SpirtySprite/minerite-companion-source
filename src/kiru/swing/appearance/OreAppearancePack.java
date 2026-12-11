package kiru.swing.appearance;

import kiru.swing.ui.ClientBrand;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;

public final class OreAppearancePack extends GeneratedPackBase {
    public static final String ID = "kiru/ore-appearance";
    private final Map<Identifier, byte[]> resources;
    public OreAppearancePack(Map<String, byte[]> resources) {
        this(ID, "Apparence des minerais · " + ClientBrand.name(), resources);
    }
    public OreAppearancePack(String id, String title, Map<String, byte[]> resources) {
        super(new PackLocationInfo(id, kiru.swing.i18n.FrenchUI.component(title), PackSource.BUILT_IN, Optional.empty()));
        this.resources = resources.entrySet().stream().collect(Collectors.toUnmodifiableMap(e -> Identifier.parse(e.getKey()), Map.Entry::getValue));
    }
    public static List<PackResources> append(List<PackResources> packs, PackType type) {
        if (type != PackType.CLIENT_RESOURCES || packs.isEmpty()) { return packs; }
        var result = OreAppearances.compile(packs);
        if (result.resources().isEmpty()) { return packs; }
        var copy = new java.util.ArrayList<>(packs); copy.add(new OreAppearancePack(result.resources())); return copy;
    }
    @Override public IoSupplier<InputStream> getRootResource(String... path) { return null; }
    @Override public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        byte[] bytes = type == PackType.CLIENT_RESOURCES ? resources.get(id) : null;
        return bytes == null ? null : () -> new ByteArrayInputStream(bytes);
    }
    @Override public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != PackType.CLIENT_RESOURCES) { return; }
        resources.forEach((id, bytes) -> {
            if (id.getNamespace().equals(namespace) && id.getPath().startsWith(path + "/")) { output.accept(id, () -> new ByteArrayInputStream(bytes)); }
        });
    }
    @Override public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? resources.keySet().stream().map(Identifier::getNamespace).collect(Collectors.toUnmodifiableSet()) : Set.of();
    }
    @Override public void close() { }
}
