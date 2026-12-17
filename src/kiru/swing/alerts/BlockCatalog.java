package kiru.swing.alerts;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class BlockCatalog {
    public record Entry(String key, String name, String model, BlockState state, boolean custom, Identifier iconModel, Identifier texture) { }
    public static List<Entry> entries = List.of();
    private static Map<BlockState, List<Entry>> byState = new IdentityHashMap<>();
    public static String error = "";

    // A worker only reads the incoming pack and frozen registry. No active catalog is modified
    // until the reload has applied, and translated names are resolved on the client thread.
    private static final class Catalog {
        final Map<BlockState,List<Entry>> states = new IdentityHashMap<>();
        final Map<String,Entry> found = new LinkedHashMap<>();
        final Map<String,String> glyphs;
        final Map<String,String> packGlyphs;
        final ClientLanguage french;
        String error = "";
        Catalog(ResourceManager resources) {
            glyphs = kiru.swing.modules.RarityOutlines.readGlyphs(resources);
            packGlyphs = kiru.swing.modules.PackGlyphs.read(resources);
            french = ClientLanguage.loadFrom(resources,List.of("fr_fr"),false);
        }
    }
    private static Catalog pending;

    public static SimplePreparableReloadListener<?> listener() {
        return new SimplePreparableReloadListener<Catalog>() {
            @Override protected Catalog prepare(ResourceManager manager, ProfilerFiller profiler) {
                return scan(manager);
            }
            @Override protected void apply(Catalog catalog, ResourceManager manager, ProfilerFiller profiler) {
                pending = catalog;
                kiru.swing.modules.PackGlyphs.publish(catalog.packGlyphs);
            }
        };
    }

    public static void ensureCurrent() {
        if (pending != null) publish(pending);
        else if (entries.isEmpty()) rebuild();
    }

    public static void rebuild() {
        publish(scan(Minecraft.getInstance().getResourceManager()));
    }

    private record Match(BlockState state, String model) {}

    private static Map<String, Identifier> icons(ResourceManager resources, List<Match> matches) {
        if (matches.isEmpty()) return Map.of();
        var needed = new java.util.HashSet<String>();
        for (var match : matches) needed.add(match.model);
        boolean usesImports = needed.stream().anyMatch(id -> id.startsWith("kiru_library:imports/"));
        var icons = new LinkedHashMap<String, Identifier>();
        resources.listResources("items", id -> id.getPath().endsWith(".json") && !id.getNamespace().equals("minecraft")).forEach((id, resource) -> {
            if (needed.isEmpty()) return;
            var original = !resource.sourcePackId().equals(kiru.swing.appearance.OreAppearancePack.ID) ? resource : resources.getResourceStack(id).stream()
                    .filter(candidate -> !candidate.sourcePackId().equals(kiru.swing.appearance.OreAppearancePack.ID)).reduce((a, b) -> b).orElse(resource);
            // Validated imports only reference their own folder or minecraft models.
            // If a custom block actually uses one of those tools, retain the normal lookup.
            if (!usesImports && original.sourcePackId().equals(kiru.swing.imports.LocalPickaxeImports.ID)) return;
            try (var reader = original.openAsReader()) {
                String path = id.getPath();
                Identifier item = Identifier.fromNamespaceAndPath(id.getNamespace(), path.substring(6, path.length() - 5));
                for (String model : models(JsonParser.parseReader(reader))) {
                    String normalized = normalize(model);
                    if (needed.remove(normalized)) icons.put(normalized, item);
                    if (normalized.endsWith("_item")) {
                        String base = normalized.substring(0, normalized.length() - 5);
                        if (needed.remove(base)) icons.put(base, item);
                    }
                }
            } catch (Exception ignored) { }
        });
        return icons;
    }

    private static Catalog scan(ResourceManager resources) {
        var catalog = new Catalog(resources);
        var matches = new ArrayList<Match>();
        resources.listResources("blockstates", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
            // Only a pack override can add a non-Minecraft model to a vanilla block.
            if (resource.sourcePackId().equals("vanilla") && id.getNamespace().equals("minecraft")) return;
            try (var reader = resource.openAsReader()) {
                String path = id.getPath();
                var blockId = Identifier.fromNamespaceAndPath(id.getNamespace(), path.substring(12, path.length() - 5));
                if (!BuiltInRegistries.BLOCK.containsKey(blockId)) { return; }
                var block = BuiltInRegistries.BLOCK.getValue(blockId);
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                if (root.has("variants")) {
                    root.getAsJsonObject("variants").entrySet().forEach(variant -> {
                        var custom = models(variant.getValue()).stream().map(BlockCatalog::normalize)
                                .filter(model -> !model.startsWith("minecraft:")).distinct().toList();
                        if (custom.isEmpty()) { return; }
                        var exact = exactState(block,variant.getKey());
                        if (exact != null) {
                            for (String model : custom) matches.add(new Match(exact,model));
                            return;
                        }
                        for (var state : block.getStateDefinition().getPossibleStates()) {
                            if (!StateRules.variant(name -> propertyValue(state, name), variant.getKey())) { continue; }
                            for (String model : custom) matches.add(new Match(state,model));
                        }
                    });
                }
                if (root.has("multipart")) {
                    for (var part : root.getAsJsonArray("multipart")) {
                        var object = part.getAsJsonObject();
                        var custom = models(object.get("apply")).stream().map(BlockCatalog::normalize)
                                .filter(model -> !model.startsWith("minecraft:")).distinct().toList();
                        if (custom.isEmpty()) { continue; }
                        for (var state : block.getStateDefinition().getPossibleStates()) {
                            if (object.has("when") && !StateRules.condition(name -> propertyValue(state, name), object.get("when"))) { continue; }
                            for (String model : custom) matches.add(new Match(state,model));
                        }
                    }
                }
            } catch (Exception failure) { catalog.error = "Some pack definitions could not be read."; }
        });
        var icons = icons(resources, matches);
        for (var match : matches) add(catalog, resources, match.state, match.model, icons.get(match.model));
        return catalog;
    }

    // Most Minerite variants specify every property of a note block. Follow the registry's
    // state transitions directly. Partial keys, alternatives and duplicates use the general matcher.
    static BlockState exactState(Block block,String variant) {
        var definition=block.getStateDefinition();
        if (variant.isEmpty()) return definition.getProperties().isEmpty()?block.defaultBlockState():null;
        String[] parts=variant.split(",");
        if (parts.length!=definition.getProperties().size()) return null;
        var seen=new java.util.HashSet<Property<?>>();
        var state=block.defaultBlockState();
        for (String pair:parts) {
            int split=pair.indexOf('=');
            if (split<=0) return null;
            var property=definition.getProperty(pair.substring(0,split));
            if (property==null || !seen.add(property)) return null;
            state=withValue(state,property,pair.substring(split+1));
            if (state==null) return null;
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState withValue(BlockState state,Property<T> property,String name) {
        var value=property.getValue(name).orElse(null);
        return value!=null && property.getName(value).equals(name) ? state.setValue(property,value) : null;
    }

    private static void publish(Catalog catalog) {
        var found=catalog.found;
        kiru.swing.i18n.FrenchItemNames.use(catalog.french);
        for (var block : BuiltInRegistries.BLOCK) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals("minecraft") || !(id.getPath().endsWith("_ore") || id.getPath().equals("ancient_debris"))) { continue; }
            var entry = new Entry("block:" + id, kiru.swing.i18n.FrenchItemNames.localize(block.getName()).getString(), "", block.defaultBlockState(), false, OreIcons.original("block:" + id, null), null);
            found.put(entry.key(), entry);
            for (var state : block.getStateDefinition().getPossibleStates()) { catalog.states.computeIfAbsent(state, ignored -> new ArrayList<>()).add(entry); }
        }
        entries = found.values().stream().sorted(Comparator.comparing(Entry::custom).reversed().thenComparing(Entry::name)).toList();
        byState=catalog.states;
        error=catalog.error;
        kiru.swing.modules.RarityOutlines.applyGlyphs(catalog.glyphs);
        pending=null;
    }

    private static void add(Catalog catalog, ResourceManager resources, BlockState state, String model, Identifier icon) {
        String key = "model:" + model;
        var entry = catalog.found.computeIfAbsent(key, ignored -> new Entry(key, humanName(model), model, state, true, OreIcons.original(key, icon), texture(resources,model,0)));
        var list = catalog.states.computeIfAbsent(state, ignored -> new ArrayList<>());
        if (!list.contains(entry)) { list.add(entry); }
    }

    public static List<Entry> at(BlockState state) { return byState.getOrDefault(state, List.of()); }

    public static ItemStack icon(Entry entry) {
        var stack = new ItemStack(entry.state().getBlock().asItem());
        if (entry.iconModel() != null) { stack.set(DataComponents.ITEM_MODEL, entry.iconModel()); }
        return stack;
    }

    private static Identifier texture(ResourceManager resources, String model, int depth) {
        if (depth > 6) { return null; }
        try {
            var id = Identifier.parse(model);
            var resource = resources.getResource(Identifier.fromNamespaceAndPath(id.getNamespace(), "models/" + id.getPath() + ".json"));
            if (resource.isEmpty()) { return null; }
            try (var reader = resource.get().openAsReader()) {
                var json = JsonParser.parseReader(reader).getAsJsonObject();
                if (json.has("textures")) {
                    var textures = json.getAsJsonObject("textures");
                    for (String key : new String[]{"all", "particle", "north", "0", "side", "texture"}) {
                        if (!textures.has(key)) { continue; }
                        String value = textures.get(key).getAsString();
                        for (int i = 0; value.startsWith("#") && i < 8; i++) {
                            var target = textures.get(value.substring(1));
                            if (target == null) { break; }
                            value = target.getAsString();
                        }
                        if (!value.startsWith("#")) {
                            var textureId = Identifier.parse(value);
                            return Identifier.fromNamespaceAndPath(textureId.getNamespace(), "textures/" + textureId.getPath() + ".png");
                        }
                    }
                }
                if (json.has("parent")) { return texture(resources,normalize(json.get("parent").getAsString()),depth+1); }
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static List<String> models(JsonElement json) {
        var result = new ArrayList<String>();
        collectModels(json, result);
        return result;
    }

    private static void collectModels(JsonElement json, List<String> result) {
        if (json == null) return;
        if (json.isJsonArray()) { for (var child : json.getAsJsonArray()) collectModels(child, result); }
        else if (json.isJsonObject()) {
            for (var entry : json.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()) { result.add(entry.getValue().getAsString()); }
                else if (!entry.getValue().isJsonPrimitive()) collectModels(entry.getValue(), result);
            }
        }
    }

    private static String propertyValue(BlockState state, String name) {
        for (var property : state.getProperties()) {
            if (property.getName().equals(name)) { return valueName(state, property); }
        }
        return null;
    }
    private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) { return property.getName(state.getValue(property)); }
    private static String normalize(String model) { return Identifier.parse(model).toString(); }
    private static String humanName(String model) {
        String path = model.substring(model.lastIndexOf('/') + 1);
        if (path.contains(":")) { path = path.substring(path.indexOf(':') + 1); }
        String[] words = path.replace('_', ' ').split(" ");
        var result = new StringBuilder();
        for (String word : words) { if (!word.isBlank()) { if (!result.isEmpty()) { result.append(' '); } result.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)); } }
        return result.toString();
    }
}
