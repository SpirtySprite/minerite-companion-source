package kiru.swing.appearance;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;

public final class OreAppearances {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final java.nio.file.Path FILE = FabricLoader.getInstance().getConfigDir().resolve("kiru-ore-appearance.json");
    private static volatile OreAppearanceData settings = load();
    public static volatile List<String> errors = List.of();
    public static volatile boolean applying;
    private static OreAppearanceData load() {
        try {
            if (Files.exists(FILE)) {
                var data = GSON.fromJson(Files.readString(FILE), OreAppearanceData.class);
                if (data != null) { data.sanitize(); return data; }
            }
        } catch (Exception failure) { log("Could not read ore appearance settings", failure); }
        return new OreAppearanceData();
    }
    public static boolean enabled() { return kiru.swing.modules.RemoteModules.allowed("textures")&&settings.enabled; }
    public static void toggleEnabled() { var data = draft(); data.enabled = !data.enabled; apply(data, message -> System.getLogger("KiruAppearance").log(System.Logger.Level.INFO, message)); }
    public static OreAppearanceData draft() { return GSON.fromJson(GSON.toJson(settings), OreAppearanceData.class); }
    public static void apply(OreAppearanceData data, java.util.function.Consumer<String> complete) {
        if (applying) { return; }
        data.sanitize();
        var snapshot = GSON.fromJson(GSON.toJson(data), OreAppearanceData.class);
        try {
            Files.createDirectories(FILE.getParent());
            var tmp = FILE.resolveSibling("kiru-ore-appearance.tmp"); Files.writeString(tmp, GSON.toJson(snapshot));
            Files.move(tmp, FILE, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception failure) { log("Could not save ore appearances", failure); complete.accept("Could not save settings"); return; }
        settings = snapshot; applying = true;
        var mc = Minecraft.getInstance();
        mc.reloadResourcePacks().whenComplete((unused, failure) -> mc.execute(() -> {
            applying = false;
            complete.accept(failure != null ? "Reload failed; check latest.log" : errors.isEmpty() ? "Applied and saved" : "Applied with " + errors.size() + " unsupported definitions; see log");
        }));
    }
    public static OreAppearanceCompiler.Result compile(List<PackResources> packs) {
        var source = new OreAppearanceCompiler.Source() {
            private final Map<String, String> originals = originals();
            @Override public byte[] read(String resource) throws Exception {
                var id = Identifier.parse(resource);
                for (int i = packs.size() - 1; i >= 0; i--) {
                    var supplier = packs.get(i).getResource(PackType.CLIENT_RESOURCES, id);
                    if (supplier != null) { try (var input = supplier.get()) { return input.readAllBytes(); } }
                }
                throw new java.io.FileNotFoundException(resource);
            }
            @Override public List<String> items() {
                var items = new java.util.LinkedHashSet<String>();
                for (var pack : packs) { for (String ns : pack.getNamespaces(PackType.CLIENT_RESOURCES)) {
                    if (ns.equals("kiru_library")) { continue; }
                    pack.listResources(PackType.CLIENT_RESOURCES, ns, "items", (id, supplier) -> { if (id.getPath().endsWith(".json")) { items.add(id.toString()); } });
                } }
                return List.copyOf(items);
            }
            @Override public String originalModel(String key, String loaded) { return originals.getOrDefault(key, loaded); }
        };
        try {
            var effective=draft();if(!kiru.swing.modules.RemoteModules.allowed("textures"))effective.enabled=false;
            var result = OreAppearanceCompiler.compile(source, effective); errors = result.errors();
            for (String error : errors) { System.getLogger("KiruAppearance").log(System.Logger.Level.WARNING, error); }
            return result;
        } catch (Exception failure) { log("Could not build ore appearance overlay", failure); errors = List.of(failure.toString()); return new OreAppearanceCompiler.Result(Map.of(), errors); }
    }
    private static Map<String, String> originals() {
        var result = new LinkedHashMap<String, String>();
        try (var input = OreAppearances.class.getResourceAsStream("/assets/kiru/ore-icons.json")) {
            var manifest = JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            for (var entry : manifest.entrySet()) {
                var id = Identifier.parse(entry.getValue().getAsString());
                try (var item = OreAppearances.class.getResourceAsStream("/assets/" + id.getNamespace() + "/items/" + id.getPath() + ".json")) {
                    var json = JsonParser.parseString(new String(item.readAllBytes(), StandardCharsets.UTF_8));
                    result.put(entry.getKey(), json.getAsJsonObject().getAsJsonObject("model").get("model").getAsString());
                }
            }
        } catch (Exception failure) { log("Could not load original ore models", failure); }
        try (var input = OreAppearances.class.getResourceAsStream("/assets/kiru/terrain-originals.json")) {
            JsonParser.parseString(new String(input.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                    .entrySet().forEach(e -> result.put(e.getKey(), e.getValue().getAsString()));
        } catch (Exception failure) { log("Could not load original terrain models", failure); }
        return result;
    }
    private static void log(String message, Exception failure) { System.getLogger("KiruAppearance").log(System.Logger.Level.WARNING, message, failure); }
}
