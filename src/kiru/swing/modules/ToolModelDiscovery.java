package kiru.swing.modules;

import com.google.gson.JsonElement;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class ToolModelDiscovery {
    private ToolModelDiscovery() { }
    public static Set<String> models(JsonElement definition) {
        var result = new LinkedHashSet<String>();
        collect(definition, result, 0);
        return Set.copyOf(result);
    }
    private static void collect(JsonElement node, Set<String> result, int depth) {
        if (node == null || depth > 32) { return; }
        if (node.isJsonArray()) {
            for (var child : node.getAsJsonArray()) { collect(child, result, depth + 1); }
        } else if (node.isJsonObject()) {
            var object = node.getAsJsonObject();
            var type = object.get("type");
            var model = object.get("model");
            if (type != null && type.isJsonPrimitive() && (type.getAsString().equals("model") || type.getAsString().equals("minecraft:model"))
                    && model != null && model.isJsonPrimitive()) { result.add(model.getAsString()); }
            for (var entry : object.entrySet()) {
                if (entry.getValue().isJsonObject() || entry.getValue().isJsonArray()) { collect(entry.getValue(), result, depth + 1); }
            }
        }
    }
    public static boolean tool(String source) {
        int colon = source.indexOf(':');
        if (colon < 1) { return false; }
        String namespace = source.substring(0, colon), path = source.substring(colon + 1);
        if (!List.of("minerite", "skins").contains(namespace) || path.contains("icon") || path.contains("gui") || path.contains("furniture")) { return false; }
        return List.of("pickaxe", "hammer", "mace", "wand", "weapon").stream().anyMatch(path::contains);
    }
    public static String name(String source) {
        return switch (source) {
            case "skins:viperbone_wand" -> "Pioche Serpent";
            case "skins:entropy_hammer" -> "Marteau de l’end";
            case "skins:echoing_mace" -> "Masse du warden";
            case "skins:blackhole_weapon" -> "Pioche du néant";
            default -> {
                String path = source.substring(source.indexOf(':') + 1);
                String title = path.substring(path.lastIndexOf('/') + 1).replace('_', ' ');
                yield title.isBlank() ? source : title.substring(0, 1).toUpperCase(Locale.ROOT) + title.substring(1);
            }
        };
    }
    public static String search(String text) {
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "").toLowerCase(Locale.ROOT);
    }
}
