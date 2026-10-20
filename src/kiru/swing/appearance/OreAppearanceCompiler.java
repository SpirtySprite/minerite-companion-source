package kiru.swing.appearance;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;


public final class OreAppearanceCompiler {
    public interface Source {
        byte[] read(String resource) throws Exception;
        List<String> items();
        default String originalModel(String key, String loadedModel) { return loadedModel; }
    }
    public record Result(Map<String, byte[]> resources, List<String> errors) { }
    private final Source source;
    private final Map<String, byte[]> output = new LinkedHashMap<>();
    private final List<String> errors = new ArrayList<>();
    private OreAppearanceCompiler(Source source) { this.source = source; }
    public static Result compile(Source source, OreAppearanceData data) {
        return new OreAppearanceCompiler(source).build(data);
    }
    private Result build(OreAppearanceData data) {
        if (!data.enabled) { return new Result(Map.of(), List.of()); }
        var icons = new LinkedHashMap<String, String>();
        for (var entry : data.entries.entrySet()) {
            var styles = entry.getValue(); styles.sanitize();
            if (styles.block.mode == OreStyle.Mode.PACK && styles.icon.mode == OreStyle.Mode.PACK) { continue; }
            String key = entry.getKey();
            String model = key.startsWith("model:") ? key.substring(6) : key.startsWith("block:") ? blockModel(key.substring(6)) : null;
            if (model == null) { continue; }
            var checkpoint = new LinkedHashMap<>(output);
            try {
                String original = source.originalModel(key, model);
                String token = UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");

                String iconSource = styles.icon.mode == OreStyle.Mode.PACK ? model : original;
                String iconModel = cloneModel(iconSource, styles.icon, "icon/" + token, new LinkedHashMap<>(), 0);
                String aliasIcon = iconModel;
                if (key.startsWith("model:")) {
                    try {
                        source.read(resource(model + "_item", "models/", ".json"));
                        if (styles.icon.mode == OreStyle.Mode.PACK) {
                            aliasIcon = cloneModel(model + "_item", styles.icon, "item/" + token, new LinkedHashMap<>(), 0);
                        }
                    } catch (Exception ignored) { }
                }
                if (styles.block.mode != OreStyle.Mode.PACK) {
                    String world = cloneModel(original, styles.block, "world/" + token, new LinkedHashMap<>(), 0);
                    output.put(resource(model, "models/", ".json"), output.get(resource(world, "models/", ".json")));
                }
                icons.put(normalize(model), iconModel);
                if (key.startsWith("model:")) { icons.put(normalize(model + "_item"), aliasIcon); }
            } catch (Exception failure) {
                output.clear(); output.putAll(checkpoint);
                errors.add(key + ": " + failure.getMessage());
            }
        }
        if (!icons.isEmpty()) {
            for (String item : source.items()) {
                try {
                    var json = JsonParser.parseString(new String(source.read(item), StandardCharsets.UTF_8));
                    if (replaceModels(json, icons)) { put(item, json.toString()); }
                } catch (Exception failure) { errors.add(item + ": " + failure.getMessage()); }
            }

            put("minecraft:atlases/blocks.json", "{\"sources\":[{\"type\":\"minecraft:directory\",\"source\":\"kiru_ores/world\",\"prefix\":\"kiru_ores/world/\"}]}");
            put("minecraft:atlases/items.json", "{\"sources\":[{\"type\":\"minecraft:directory\",\"source\":\"kiru_ores/icon\",\"prefix\":\"kiru_ores/icon/\"},{\"type\":\"minecraft:directory\",\"source\":\"kiru_ores/item\",\"prefix\":\"kiru_ores/item/\"}]}");
        }
        return new Result(Map.copyOf(output), List.copyOf(errors));
    }
    private String cloneModel(String model, OreStyle style, String scope, Map<String, String> seen, int depth) throws Exception {
        model = normalize(model);
        if (model.startsWith("minecraft:builtin/")) { return model; }
        if (depth > 24) { throw new IllegalArgumentException("Model parent chain too deep"); }
        if (seen.containsKey(model)) { throw new IllegalArgumentException("Cyclic model parent: " + model); }
        String target = "kiru_appearance:" + scope + "/" + seen.size(); seen.put(model, target);
        if (style.mode == OreStyle.Mode.SOLID || style.mode == OreStyle.Mode.BORDERED) {
            String texture = "kiru_appearance:kiru_ores/" + scope;
            var bytes = new ByteArrayOutputStream(); ImageIO.write(OreTexturePixels.flat(style), "PNG", bytes);
            output.put(resource(texture, "textures/", ".png"), bytes.toByteArray());
            put(resource(target, "models/", ".json"), "{\"parent\":\"minecraft:block/cube_all\",\"textures\":{\"all\":\"" + texture + "\",\"particle\":\"" + texture + "\"}}");
            return target;
        }
        var json = JsonParser.parseString(new String(source.read(resource(model, "models/", ".json")), StandardCharsets.UTF_8)).getAsJsonObject();
        if (json.has("parent")) { json.addProperty("parent", cloneModel(json.get("parent").getAsString(), style, scope, seen, depth + 1)); }
        if (style.mode == OreStyle.Mode.TINTED && json.has("textures")) {
            var textures = json.getAsJsonObject("textures");
            for (var e : textures.entrySet()) {
                String ref = e.getValue().getAsString(); if (ref.startsWith("#")) { continue; }
                String targetTexture = "kiru_appearance:kiru_ores/" + scope + "/" + UUID.nameUUIDFromBytes(ref.getBytes(StandardCharsets.UTF_8));
                String file = resource(ref, "textures/", ".png");
                var image = ImageIO.read(new ByteArrayInputStream(source.read(file)));
                if (image == null) { throw new IllegalArgumentException("Unreadable texture " + file); }
                var bytes = new ByteArrayOutputStream(); ImageIO.write(OreTexturePixels.tint(image, style), "PNG", bytes);
                output.put(resource(targetTexture, "textures/", ".png"), bytes.toByteArray());
                try { output.put(resource(targetTexture, "textures/", ".png.mcmeta"), source.read(file + ".mcmeta")); } catch (Exception ignored) { }
                e.setValue(new com.google.gson.JsonPrimitive(targetTexture));
            }
        }
        put(resource(target, "models/", ".json"), json.toString()); return target;
    }
    private static boolean replaceModels(JsonElement json, Map<String, String> models) {
        boolean changed = false;
        if (json.isJsonObject()) {
            for (var e : json.getAsJsonObject().entrySet()) {
                if (e.getKey().equals("model") && e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isString()) {
                    String replacement = models.get(normalize(e.getValue().getAsString()));
                    if (replacement != null) { e.setValue(new com.google.gson.JsonPrimitive(replacement)); changed = true; }
                } else { changed |= replaceModels(e.getValue(), models); }
            }
        } else if (json.isJsonArray()) { for (var e : json.getAsJsonArray()) { changed |= replaceModels(e, models); } }
        return changed;
    }
    private void put(String path, String value) { output.put(path, value.getBytes(StandardCharsets.UTF_8)); }
    public static String normalize(String id) { return id.contains(":") ? id : "minecraft:" + id; }
    public static String blockModel(String block) { var parts = normalize(block).split(":", 2); return parts[0] + ":block/" + parts[1]; }
    public static String resource(String id, String prefix, String suffix) { var parts = normalize(id).split(":", 2); return parts[0] + ":" + prefix + parts[1] + suffix; }
}
