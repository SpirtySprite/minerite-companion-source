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
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class BlockCatalog {
    public record Entry(String key, String name, String model, BlockState state, boolean custom, Identifier iconModel, Identifier texture) { }
    public static List<Entry> entries = List.of();
    private static final Map<BlockState, List<Entry>> BY_STATE = new IdentityHashMap<>();
    public static String error = "";

    public static void rebuild() {
        kiru.swing.modules.RarityOutlines.reloadFromPack();
        var mc = Minecraft.getInstance();
        var resources = mc.getResourceManager();
        var found = new LinkedHashMap<String, Entry>();
        var icons = new LinkedHashMap<String, Identifier>();
        BY_STATE.clear();
        error = "";
        resources.listResources("items", id -> id.getPath().endsWith(".json") && !id.getNamespace().equals("minecraft")).forEach((id, resource) -> {
            var original = resources.getResourceStack(id).stream()
                    .filter(candidate -> !candidate.sourcePackId().equals(kiru.swing.appearance.OreAppearancePack.ID)).reduce((a, b) -> b).orElse(resource);
            try (var reader = original.openAsReader()) {
                String path = id.getPath();
                Identifier item = Identifier.fromNamespaceAndPath(id.getNamespace(), path.substring(6, path.length() - 5));
                for (String model : models(JsonParser.parseReader(reader))) {
                    String normalized = normalize(model); icons.putIfAbsent(normalized, item);
                    if (normalized.endsWith("_item")) { icons.putIfAbsent(normalized.substring(0, normalized.length() - 5), item); }
                }
            } catch (Exception ignored) { }
        });
        resources.listResources("blockstates", id -> id.getPath().endsWith(".json")).forEach((id, resource) -> {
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
                        for (var state : block.getStateDefinition().getPossibleStates()) {
                            if (!StateRules.variant(name -> propertyValue(state, name), variant.getKey())) { continue; }
                            for (String model : custom) { add(found, state, model, icons.get(model)); }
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
                            for (String model : custom) { add(found, state, model, icons.get(model)); }
                        }
                    }
                }
            } catch (Exception failure) { error = "Some pack definitions could not be read."; }
        });
        for (var block : BuiltInRegistries.BLOCK) {
            var id = BuiltInRegistries.BLOCK.getKey(block);
            if (!id.getNamespace().equals("minecraft") || !(id.getPath().endsWith("_ore") || id.getPath().equals("ancient_debris"))) { continue; }
            var entry = new Entry("block:" + id, kiru.swing.i18n.FrenchItemNames.localize(block.getName()).getString(), "", block.defaultBlockState(), false, OreIcons.original("block:" + id, null), null);
            found.put(entry.key(), entry);
            for (var state : block.getStateDefinition().getPossibleStates()) { BY_STATE.computeIfAbsent(state, ignored -> new ArrayList<>()).add(entry); }
        }
        entries = found.values().stream().sorted(Comparator.comparing(Entry::custom).reversed().thenComparing(Entry::name)).toList();
    }

    private static void add(Map<String, Entry> found, BlockState state, String model, Identifier icon) {
        String key = "model:" + model;
        var entry = found.computeIfAbsent(key, ignored -> new Entry(key, humanName(model), model, state, true, OreIcons.original(key, icon), texture(model, 0)));
        var list = BY_STATE.computeIfAbsent(state, ignored -> new ArrayList<>());
        if (!list.contains(entry)) { list.add(entry); }
    }

    public static List<Entry> at(BlockState state) { return BY_STATE.getOrDefault(state, List.of()); }

    public static ItemStack icon(Entry entry) {
        var stack = new ItemStack(entry.state().getBlock().asItem());
        if (entry.iconModel() != null) { stack.set(DataComponents.ITEM_MODEL, entry.iconModel()); }
        return stack;
    }

    private static Identifier texture(String model, int depth) {
        if (depth > 6) { return null; }
        try {
            var id = Identifier.parse(model);
            var resource = Minecraft.getInstance().getResourceManager().getResource(Identifier.fromNamespaceAndPath(id.getNamespace(), "models/" + id.getPath() + ".json"));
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
                if (json.has("parent")) { return texture(normalize(json.get("parent").getAsString()), depth + 1); }
            }
        } catch (Exception ignored) { }
        return null;
    }

    private static List<String> models(JsonElement json) {
        var result = new ArrayList<String>();
        if (json == null) { return result; }
        if (json.isJsonArray()) { json.getAsJsonArray().forEach(child -> result.addAll(models(child))); }
        else if (json.isJsonObject()) {
            for (var entry : json.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive() && entry.getValue().getAsJsonPrimitive().isString()) { result.add(entry.getValue().getAsString()); }
                else if (!entry.getValue().isJsonPrimitive()) { result.addAll(models(entry.getValue())); }
            }
        }
        return result;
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
