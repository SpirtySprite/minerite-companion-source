package kiru.swing.imports;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.CRC32;


public final class PickaxeImportReader {
    private static final Pattern SLUG = Pattern.compile("[a-z0-9][a-z0-9_-]*");
    public record Entry(String id, String name, String group, String source, String animation, int breakFrames) { }
    public record Catalog(List<Entry> entries, List<String> errors) { }
    public record Snapshot(Map<String, byte[]> resources, Catalog catalog) { }
    public static final String CATALOG = "kiru:imported-pickaxes.json";
    private record Loaded(Map<String, byte[]> files, Entry entry, String error) {}

    public static Snapshot read(Path root) {
        var output = new LinkedHashMap<String, byte[]>();
        var entries = new ArrayList<Entry>();
        var errors = new ArrayList<String>();
        if (!Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return new Snapshot(Map.of(), new Catalog(List.of(), List.of()));
        try (var directories = Files.list(root)) {
            var folders = directories.filter(path -> !path.getFileName().toString().startsWith(".")
                && Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)).sorted().toList();
            int workers = Math.clamp(Runtime.getRuntime().availableProcessors() / 2, 1, 4);
            if (folders.size() <= 1 || workers == 1) {
                for (Path folder : folders) append(load(folder), output, entries, errors);
            } else {
                // A few independent folders can overlap filesystem latency. Merge them in
                // sorted order so the browser, catalog bytes and errors stay deterministic.
                var threads = Thread.ofPlatform().daemon().name("Vector model reader ", 0).factory();
                try (var pool = java.util.concurrent.Executors.newFixedThreadPool(Math.min(workers, folders.size()), threads)) {
                    var jobs = folders.stream().map(folder -> pool.submit(() -> load(folder))).toList();
                    for (var job : jobs) {
                        try {
                            append(job.get(), output, entries, errors);
                        } catch (java.util.concurrent.ExecutionException failure) {
                            if (failure.getCause() instanceof Error error) throw error;
                            throw failure;
                        }
                    }
                }
            }
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
            errors.add("Import interrupted");
        } catch (Exception failure) { errors.add("Could not scan imports: " + failure.getMessage()); }
        var catalog = new Catalog(List.copyOf(entries), List.copyOf(errors));
        if (!entries.isEmpty() || !errors.isEmpty()) output.put(CATALOG, new Gson().toJson(catalog).getBytes(StandardCharsets.UTF_8));
        return new Snapshot(Map.copyOf(output), catalog);
    }

    private static void append(Loaded result, Map<String,byte[]> output, List<Entry> entries, List<String> errors) {
        if (result.error() != null) errors.add(result.error());
        else {
            output.putAll(result.files());
            entries.add(result.entry());
        }
    }

    private static Loaded load(Path folder) {
        try {
            return readFolder(folder);
        } catch (Exception failure) {
            return new Loaded(Map.of(), null, folder.getFileName() + ": " + failure.getMessage());
        }
    }

    private static Loaded readFolder(Path folder) throws java.io.IOException {
        String slug = folder.getFileName().toString();
        if (!SLUG.matcher(slug).matches()) { throw new IllegalArgumentException("Use a lowercase folder name"); }
        Path manifestFile = folder.resolve("pickaxe.json");
        if (!Files.isRegularFile(manifestFile, LinkOption.NOFOLLOW_LINKS)) throw new IllegalArgumentException("Missing pickaxe.json");
        var manifest = JsonParser.parseString(Files.readString(manifestFile)).getAsJsonObject();
        String name = manifest.get("name").getAsString().strip(), model = manifest.get("model").getAsString();
        if (name.isEmpty() || name.length() > 80) { throw new IllegalArgumentException("Missing or overly long name"); }
        String prefix = "kiru_library:imports/" + slug + "/";
        if (!model.startsWith(prefix) || !validIdentifier(model)) { throw new IllegalArgumentException("Model must belong to " + prefix); }
        var local = new LinkedHashMap<String, byte[]>(); Path assets = folder.resolve("assets");
        if (!Files.isDirectory(assets, LinkOption.NOFOLLOW_LINKS)) { throw new IllegalArgumentException("Missing assets folder"); }
        // Files.find uses the traversal's attributes and never follows links without FOLLOW_LINKS.
        try (var paths = Files.find(assets, Integer.MAX_VALUE, (file, attrs) -> attrs.isRegularFile())) {
            for (Path file : paths.toList()) {
                String path = assets.relativize(file).toString().replace('\\', '/');
                if (!(path.startsWith("kiru_library/models/imports/" + slug + "/") && path.endsWith(".json")
                        || path.startsWith("kiru_library/textures/imports/" + slug + "/") && (path.endsWith(".png") || path.endsWith(".png.mcmeta")))) {
                    throw new IllegalArgumentException("Asset outside this pickaxe's models/textures: " + path);
                }
                String resource = "kiru_library:" + path.substring("kiru_library/".length());
                if (!validIdentifier(resource)) { throw new IllegalArgumentException("Invalid asset path " + path); }
                byte[] bytes = Files.readAllBytes(file);
                if (path.endsWith(".mcmeta")) JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
                if (path.endsWith(".png") && !validPng(bytes)) throw new IllegalArgumentException("Unreadable texture " + path);
                local.put(resource, bytes);
            }
        }
        String modelResource = resource(model, "models/", ".json");
        if (!local.containsKey(modelResource)) { throw new IllegalArgumentException("Missing model " + model); }
        var parents = new java.util.HashMap<String, String>();
        for (var file : local.entrySet()) {
            if (!file.getKey().contains(":models/")) { continue; }
            var json = references(file.getValue());
            validateModel(json, prefix, local);
            if (json.has("parent")) {
                String ref = json.get("parent").getAsString();
                if (ref.startsWith("kiru_library:")) parents.put(file.getKey(), resource(ref, "models/", ".json"));
            }
        }
        checkParents(parents);
        String id = "kiru_library:imports/" + slug;
        var definition = new JsonObject(); var itemModel = new JsonObject(); itemModel.addProperty("type", "minecraft:model"); itemModel.addProperty("model", model); definition.add("model", itemModel);
        if (manifest.has("itemDefinition")) {
            definition = manifest.getAsJsonObject("itemDefinition");
            if (!definition.has("model") || !definition.get("model").isJsonObject()) { throw new IllegalArgumentException("Missing item model graph"); }
            validateDefinition(definition, prefix, local);
        }
        local.put(resource(id, "items/", ".json"), definition.toString().getBytes(StandardCharsets.UTF_8));
        var entry = new Entry(id, name, "Imported", manifest.has("source") ? manifest.get("source").getAsString() : model, manifest.has("animation") ? manifest.get("animation").getAsString() : "", breakFrames(definition));
        return new Loaded(local, entry, null);
    }

    // Only the dependency graph is used here. Validate the rest of the JSON stream
    // without materializing another tree of every vertex, cube and rotation.
    static JsonObject references(byte[] bytes) throws java.io.IOException {
        try (var in = new JsonReader(new java.io.StringReader(new String(bytes, StandardCharsets.UTF_8)))) {
            in.setStrictness(com.google.gson.Strictness.LENIENT);
            var result = new JsonObject();
            in.beginObject();
            while (in.hasNext()) {
                String key = in.nextName();
                switch (key) {
                    case "parent", "textures", "overrides" -> result.add(key, JsonParser.parseReader(in));
                    default -> in.skipValue();
                }
            }
            in.endObject();
            in.setStrictness(com.google.gson.Strictness.LEGACY_STRICT);
            if (in.peek() != com.google.gson.stream.JsonToken.END_DOCUMENT) throw new IllegalArgumentException("Trailing model data");
            return result;
        }
    }
    // Validate the PNG envelope and chunk checksums. Minecraft's sprite loader decodes the pixels once.
    static boolean validPng(byte[] bytes) {
        var data = ByteBuffer.wrap(bytes);
        if (data.remaining() < 45 || data.getLong() != 0x89504E470D0A1A0AL) return false;
        var crc = new CRC32();
        boolean pixels = false;
        while (data.remaining() >= 12) {
            int length = data.getInt(), offset = data.position(), type = data.getInt();
            if (length < 0 || length > data.remaining() - 4) return false;
            if (offset == 12 && (type != 0x49484452 || length != 13 || data.getInt(offset + 4) <= 0
                    || data.getInt(offset + 8) <= 0)) return false;
            crc.reset();
            crc.update(bytes, offset, length + 4);
            data.position(offset + length + 4);
            if ((int) crc.getValue() != data.getInt()) return false;
            if (type == 0x49444154 && length > 0) pixels = true;
            if (type == 0x49454E44) return pixels && length == 0;
        }
        return false;
    }
    static boolean validIdentifier(String value) {
        int split = value.indexOf(':');
        if (split <= 0 || split == value.length() - 1) return false;
        for (int i = 0; i < value.length(); i++) {
            if (i == split) continue;
            char c = value.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-') continue;
            if (c != '.' && !(c == '/' && i > split)) return false;
            if (i > 0 && value.charAt(i - 1) == c) return false;
        }
        return true;
    }
    private static String resource(String ref, String prefix, String suffix) {
        int split = ref.indexOf(':') + 1;
        return ref.substring(0, split) + prefix + ref.substring(split) + suffix;
    }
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
    private static void checkParents(Map<String, String> parents) {
        var checked = new java.util.HashSet<String>();
        var path = new java.util.HashSet<String>();
        for (String model : parents.keySet()) {
            while (model != null && !checked.contains(model)) {
                if (!path.add(model)) throw new IllegalArgumentException("Cyclic model parent");
                model = parents.get(model);
            }
            checked.addAll(path);
            path.clear();
        }
    }
}
