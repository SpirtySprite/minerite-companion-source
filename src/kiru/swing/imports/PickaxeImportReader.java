package kiru.swing.imports;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

 
public final class PickaxeImportReader {
    public record Entry(String id, String name, String group, String source, String animation, int breakFrames) { }
    public record Catalog(List<Entry> entries, List<String> errors) { }
    public record Snapshot(Map<String, byte[]> resources, Catalog catalog) { }
    public static final String CATALOG = "kiru:imported-pickaxes.json";
    public static Snapshot read(Path root) {
        var output = new LinkedHashMap<String, byte[]>(); var entries = new ArrayList<Entry>(); var errors = new ArrayList<String>();
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) { return new Snapshot(Map.of(), new Catalog(List.of(), List.of())); }
        try (var directories = Files.list(root)) {
            for (var folder : directories.filter(p -> Files.isDirectory(p, LinkOption.NOFOLLOW_LINKS)).sorted().toList()) {
                if (folder.getFileName().toString().startsWith(".")) { continue; }
                try {
                    String slug = folder.getFileName().toString();
                    if (!slug.matches("[a-z0-9][a-z0-9_-]*")) { throw new IllegalArgumentException("Use a lowercase folder name"); }
                    var manifest = JsonParser.parseString(Files.readString(folder.resolve("pickaxe.json"))).getAsJsonObject();
                    String name = manifest.get("name").getAsString().strip(), model = manifest.get("model").getAsString();
                    if (name.isEmpty() || name.length() > 80) { throw new IllegalArgumentException("Missing or overly long name"); }
                    String prefix = "kiru_library:imports/" + slug + "/";
                    if (!model.startsWith(prefix) || !validIdentifier(model)) { throw new IllegalArgumentException("Model must belong to " + prefix); }
                    var local = new LinkedHashMap<String, byte[]>(); Path assets = folder.resolve("assets");
                    if (!Files.isDirectory(assets, LinkOption.NOFOLLOW_LINKS)) { throw new IllegalArgumentException("Missing assets folder"); }
                    try (var paths = Files.walk(assets)) {
                        for (Path file : paths.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS)).toList()) {
                            if (hasSymbolicParent(assets, file)) { continue; }
                            String path = assets.relativize(file).toString().replace('\\', '/');
                            if (!(path.startsWith("kiru_library/models/imports/" + slug + "/") && path.endsWith(".json")
                                    || path.startsWith("kiru_library/textures/imports/" + slug + "/") && (path.endsWith(".png") || path.endsWith(".png.mcmeta")))) {
                                throw new IllegalArgumentException("Asset outside this pickaxe's models/textures: " + path);
                            }
                            String resource = "kiru_library:" + path.substring("kiru_library/".length());
                            if (!validIdentifier(resource)) { throw new IllegalArgumentException("Invalid asset path " + path); }
                            byte[] bytes = Files.readAllBytes(file);
                            if (path.endsWith(".json") || path.endsWith(".mcmeta")) { JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject(); }
                            else if (ImageIO.read(new ByteArrayInputStream(bytes)) == null) { throw new IllegalArgumentException("Unreadable texture " + path); }
                            local.put(resource, bytes);
                        }
                    }
                    String modelResource = resource(model, "models/", ".json");
                    if (!local.containsKey(modelResource)) { throw new IllegalArgumentException("Missing model " + model); }
                    for (var file : local.entrySet()) {
                        if (!file.getKey().contains(":models/")) { continue; }
                        var json = JsonParser.parseString(new String(file.getValue(), StandardCharsets.UTF_8)).getAsJsonObject();
                        validateModel(json, prefix, local);
                        checkParents(file.getKey(), local, new java.util.HashSet<>());
                    }
                    String id = "kiru_library:imports/" + slug;
                    var definition = new JsonObject(); var itemModel = new JsonObject(); itemModel.addProperty("type", "minecraft:model"); itemModel.addProperty("model", model); definition.add("model", itemModel);
                    if (manifest.has("itemDefinition")) {
                        definition = manifest.getAsJsonObject("itemDefinition").deepCopy();
                        if (!definition.has("model") || !definition.get("model").isJsonObject()) { throw new IllegalArgumentException("Missing item model graph"); }
                        validateDefinition(definition, prefix, local);
                    }
                    local.put(resource(id, "items/", ".json"), definition.toString().getBytes(StandardCharsets.UTF_8));
                    entries.add(new Entry(id, name, "Imported", manifest.has("source") ? manifest.get("source").getAsString() : model, manifest.has("animation") ? manifest.get("animation").getAsString() : "", breakFrames(definition)));
                    output.putAll(local);
                } catch (Exception failure) { errors.add(folder.getFileName() + ": " + failure.getMessage()); }
            }
        } catch (Exception failure) { errors.add("Could not scan imports: " + failure.getMessage()); }
        var catalog = new Catalog(List.copyOf(entries), List.copyOf(errors));
        if (!entries.isEmpty()) {
            byte[] atlas = "{\"sources\":[{\"type\":\"minecraft:directory\",\"source\":\"imports\",\"prefix\":\"imports/\"}]}".getBytes(StandardCharsets.UTF_8);
            output.put("minecraft:atlases/items.json", atlas); output.put("minecraft:atlases/blocks.json", atlas);
        }
        if (!entries.isEmpty() || !errors.isEmpty()) { output.put(CATALOG, new Gson().toJson(catalog).getBytes(StandardCharsets.UTF_8)); }
        return new Snapshot(Map.copyOf(output), catalog);
    }
    private static boolean hasSymbolicParent(Path root, Path file) {
        for (Path p = file.getParent(); p != null && p.startsWith(root); p = p.getParent()) { if (Files.isSymbolicLink(p)) { return true; } }
        return false;
    }
    private static boolean validIdentifier(String value) { return value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+") && !value.contains("..") && !value.contains("//"); }
    private static String resource(String ref, String prefix, String suffix) { var parts = ref.split(":", 2); return parts[0] + ":" + prefix + parts[1] + suffix; }
    private static int breakFrames(JsonElement node) {
        if (node.isJsonArray()) { int count = 0; for (var child : node.getAsJsonArray()) { count = Math.max(count, breakFrames(child)); } return count; }
        if (!node.isJsonObject()) { return 0; }
        var json = node.getAsJsonObject();
        if (json.has("property") && json.get("property").getAsString().equals("minecraft:custom_model_data")
                && json.has("index") && json.get("index").getAsInt() == 1 && json.has("entries")) { return json.getAsJsonArray("entries").size(); }
        int count = 0; for (var child : json.entrySet()) { count = Math.max(count, breakFrames(child.getValue())); } return count;
    }
    private static void validateDefinition(JsonElement node, String prefix, Map<String, byte[]> files) {
        if (node.isJsonArray()) { for (var child : node.getAsJsonArray()) { validateDefinition(child, prefix, files); } }
        else if (node.isJsonObject()) {
            for (var entry : node.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive()) {
                    validateRef(entry.getValue().getAsString(), prefix, "models/", ".json", files);
                } else { validateDefinition(entry.getValue(), prefix, files); }
            }
        }
    }
    private static void validateModel(JsonObject json, String prefix, Map<String, byte[]> files) {
        if (json.has("parent")) { validateRef(json.get("parent").getAsString(), prefix, "models/", ".json", files); }
        if (json.has("textures")) { for (var texture : json.getAsJsonObject("textures").entrySet()) {
            String ref = texture.getValue().getAsString(); if (!ref.startsWith("#")) { validateRef(ref, prefix, "textures/", ".png", files); }
        } }
        if (json.has("overrides")) { for (var override : json.getAsJsonArray("overrides")) { validateRef(override.getAsJsonObject().get("model").getAsString(), prefix, "models/", ".json", files); } }
    }
    private static void validateRef(String ref, String prefix, String kind, String suffix, Map<String, byte[]> files) {
        if (!ref.contains(":")) { ref = "minecraft:" + ref; }
        if (!validIdentifier(ref)) { throw new IllegalArgumentException("Invalid reference " + ref); }
        if (ref.startsWith("minecraft:")) { return; }
        if (!ref.startsWith(prefix) || !files.containsKey(resource(ref, kind, suffix))) { throw new IllegalArgumentException("Missing local dependency " + ref); }
    }
    private static void checkParents(String model, Map<String, byte[]> files, java.util.Set<String> seen) {
        if (!seen.add(model)) { throw new IllegalArgumentException("Cyclic model parent"); }
        var json = JsonParser.parseString(new String(files.get(model), StandardCharsets.UTF_8)).getAsJsonObject();
        if (json.has("parent")) {
            String ref = json.get("parent").getAsString();
            if (ref.startsWith("kiru_library:")) { checkParents(resource(ref, "models/", ".json"), files, seen); }
        }
    }
}
