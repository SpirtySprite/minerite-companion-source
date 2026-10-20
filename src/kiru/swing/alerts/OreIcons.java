package kiru.swing.alerts;

import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

public final class OreIcons {
    private static final Map<String, Identifier> ORIGINALS = load();
    private static Map<String, Identifier> load() {
        var result = new HashMap<String, Identifier>();
        try (var stream = OreIcons.class.getResourceAsStream("/assets/kiru/ore-icons.json")) {
            if (stream != null) {
                JsonParser.parseReader(new java.io.InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject()
                        .entrySet().forEach(entry -> result.put(entry.getKey(), Identifier.parse(entry.getValue().getAsString())));
            }
        } catch (Exception failure) { System.getLogger("KiruOreIcons").log(System.Logger.Level.WARNING, "Could not load original ore icons", failure); }
        return Map.copyOf(result);
    }
    public static Identifier original(String key, Identifier fallback) { return ORIGINALS.getOrDefault(key, fallback); }
}
