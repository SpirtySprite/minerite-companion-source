package kiru.swing.addons;

import com.google.gson.*;
import java.util.*;

public record AddonManifest(String id, String name, String author, String version, String description,
        Set<String> minecraft, Set<String> permissions) {
    public static final int API = 1;
    public static final Set<String> PERMISSIONS = Set.of("player", "inventory", "session", "counters", "chat", "commands", "appearance", "hud", "screens", "keys");
    public static boolean identifier(String value) { return value != null && value.matches("[a-z][a-z0-9_-]{1,47}"); }
    public static AddonManifest parse(String json) {
        if (json.length() > 16384) throw new IllegalArgumentException("Manifeste trop volumineux");
        var root = JsonParser.parseString(json).getAsJsonObject();
        if (root.get("api").getAsInt() != API) throw new IllegalArgumentException("Version d’API incompatible");
        String id = text(root, "id", 48), version = text(root, "version", 64);
        if (!identifier(id) || !kiru.swing.update.UpdateRules.version(version)) throw new IllegalArgumentException("Identifiant ou version invalide");
        var games = strings(root, "minecraft"); var permissions = strings(root, "permissions");
        if (games.isEmpty() || !Set.of("26.2", "26.3").containsAll(games) || !PERMISSIONS.containsAll(permissions)) throw new IllegalArgumentException("Compatibilité ou permission inconnue");
        return new AddonManifest(id, text(root, "name", 64), text(root, "author", 64), version, text(root, "description", 320), games, permissions);
    }
    static String text(JsonObject root, String key, int max) {
        String value = root.get(key).getAsString().strip();
        if (value.isEmpty() || value.length() > max || value.chars().anyMatch(Character::isISOControl)) throw new IllegalArgumentException("Champ invalide : " + key);
        return value;
    }
    private static Set<String> strings(JsonObject root, String key) {
        var result = new LinkedHashSet<String>();
        for (var value : root.getAsJsonArray(key)) if (!result.add(value.getAsString())) throw new IllegalArgumentException("Valeur répétée : " + key);
        return Set.copyOf(result);
    }
}
