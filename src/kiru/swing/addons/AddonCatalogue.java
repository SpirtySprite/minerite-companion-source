package kiru.swing.addons;

import com.google.gson.*;
import java.net.URI;
import java.util.*;

public record AddonCatalogue(List<Entry> entries, Map<String, String> revoked) {
    public static final String BASE = "https://plugins.voidwake.fr/minerite-companion/";
    public record Entry(AddonManifest manifest, URI url, String sha256, int size) {}
    public static AddonCatalogue parse(String json) {
        if (json.length() > 262144) throw new IllegalArgumentException("Catalogue trop volumineux");
        var root = JsonParser.parseString(json).getAsJsonObject();
        if (root.get("schema").getAsInt() != 1) throw new IllegalArgumentException("Catalogue incompatible");
        var entries = new ArrayList<Entry>();
        var ids = new HashSet<String>();
        for (var value : root.getAsJsonArray("addons")) {
            if (entries.size() >= 200) throw new IllegalArgumentException("Trop d’extensions");
            var row = value.getAsJsonObject();
            var manifest = AddonManifest.parse(row.getAsJsonObject("manifest").toString());
            String hash = AddonManifest.text(row, "sha256", 64), path = AddonManifest.text(row, "file", 160);
            int size = row.get("size").getAsInt();
            if (!ids.add(manifest.id() + "@" + manifest.version()) || !hash.matches("[a-f0-9]{64}") || !path.equals("addons/" + manifest.id() + "-" + manifest.version() + ".zip") || size < 1 || size > AddonPackage.MAX_BYTES) throw new IllegalArgumentException("Entrée de catalogue invalide");
            entries.add(new Entry(manifest, URI.create(BASE + path), hash, size));
        }
        var revoked = new LinkedHashMap<String, String>();
        for (var row : root.getAsJsonObject("revoked").entrySet()) {
            String reason = row.getValue().getAsString().strip();
            if (!row.getKey().matches("[a-f0-9]{64}") || reason.isEmpty() || reason.length() > 240 || revoked.size() >= 1000) throw new IllegalArgumentException("Révocation invalide");
            revoked.put(row.getKey(), reason);
        }
        return new AddonCatalogue(List.copyOf(entries), Map.copyOf(revoked));
    }
}
