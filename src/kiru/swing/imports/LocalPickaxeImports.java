package kiru.swing.imports;

import kiru.swing.ui.ClientBrand;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import kiru.swing.appearance.OreAppearancePack;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;

public final class LocalPickaxeImports {
    public static final String ID = "kiru/local-pickaxes";
    public static Path folder() { return ImportSnapshots.folder(); }
    public static void createFolder() {
        try {
            var root = folder(); Files.createDirectories(root);
            if (!Files.exists(root.resolve("README.txt"))) { Files.writeString(root.resolve("README.txt"), "Modèles de pioche · " + ClientBrand.name() + "\nEach lowercase subfolder contains pickaxe.json plus assets/kiru_library/models/imports/<folder>/ and textures/imports/<folder>/.\nUse import_pickaxe.py to prepare a Nexo model automatically.\nIn game: Right Shift > Pickaxe studio > Reload. F3+T also reloads this library.\nNo restart is needed after the import feature is installed.\n"); }
        } catch (Exception failure) { System.getLogger("KiruImports").log(System.Logger.Level.WARNING, "Could not create imports folder", failure); }
    }
    public static List<PackResources> append(List<PackResources> packs, PackType type) {
        if (type != PackType.CLIENT_RESOURCES || packs.isEmpty()) { return packs; }
        var snapshot = ImportSnapshots.current();
        for (String error : snapshot.catalog().errors()) { System.getLogger("KiruImports").log(System.Logger.Level.WARNING, error); }
        var resources = PersonalHandSkin.apply(snapshot.resources());
        if (resources.isEmpty()) { return packs; }
        var copy = new java.util.ArrayList<>(packs);
        copy.add(new OreAppearancePack(ID, "Modèles de pioche · " + ClientBrand.name(), resources)); return copy;
    }
}
