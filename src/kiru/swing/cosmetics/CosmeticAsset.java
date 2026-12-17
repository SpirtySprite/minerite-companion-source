package kiru.swing.cosmetics;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Baked mesh and its body attachment, shared by the world and wardrobe renderers. */
record CosmeticAsset(String id, String label, Anchor anchor, CosmeticMesh mesh, CosmeticAnimator animator, Identifier texture,
                     float x, float y, float z, float scale) {
    enum Anchor {BODY, HEAD, RIGHT_ARM, RIGHT_LEG}

    static com.google.gson.JsonObject manifest(String id) throws IOException {
        String directory = "/assets/kiru/cosmetics/" + id + "/";
        var manifest = CosmeticAsset.class.getResourceAsStream(directory + "cosmetic.json");
        if (manifest == null) throw new IOException("Missing manifest for " + id);
        try (var reader = new InputStreamReader(manifest, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    static CosmeticAsset load(String id) throws IOException {
        String directory = "/assets/kiru/cosmetics/" + id + "/";
        var json = manifest(id);
        var attachment = json.getAsJsonObject("attachment");
        var position = attachment.getAsJsonArray("translation");
        var mesh = CosmeticMesh.read(CosmeticAsset.class.getResourceAsStream(directory + "model.mesh"));
        var texture = Identifier.fromNamespaceAndPath("kiru", "cosmetics/" + id + "/" + json.get("texture").getAsString());
        var anchor = Anchor.valueOf(attachment.get("part").getAsString().toUpperCase(java.util.Locale.ROOT));
        return new CosmeticAsset(id, json.get("name").getAsString(), anchor, mesh, new CosmeticAnimator(mesh), texture,
            position.get(0).getAsFloat(), position.get(1).getAsFloat(), position.get(2).getAsFloat(),
            attachment.get("scale").getAsFloat());
    }

    LocalCosmetics.Frame frame(String clip, double position, double now, boolean loop, double size) {
        float[] pose = animator.sample(id + "." + clip, position, now, loop);
        return new LocalCosmetics.Frame(mesh, pose, texture, x, y, z, (float) (scale * size), anchor);
    }

    record Bounds(float radius, float bottom, float top) {}

    float duration(String phase) { return mesh.duration(id + "." + phase); }

    Bounds bounds(String... phases) {
        float radiusSquared = 0, bottom = Float.POSITIVE_INFINITY, top = Float.NEGATIVE_INFINITY;
        var point = new Vector3f();
        for (String phase : phases) {
            String clip = id + "." + phase;
            float duration = duration(phase);
            if (duration == 0) continue;
            int steps = phase.equals("flourish") ? 16 : 4;
            for (int step = 0; step <= steps; step++) {
                var matrices = mesh.matrices(mesh.sample(clip, duration * step / steps, false));
                for (var part : mesh.parts) {
                    var vertices = part.vertices();
                    var matrix = matrices[part.node()];
                    for (int i = 0; i < vertices.length; i += 8) {
                        matrix.transformPosition(point.set(vertices[i], vertices[i + 1], vertices[i + 2]));
                        radiusSquared = Math.max(radiusSquared, point.x * point.x + point.z * point.z);
                        bottom = Math.min(bottom, point.y);
                        top = Math.max(top, point.y);
                    }
                }
            }
        }
        return new Bounds((float) Math.sqrt(radiusSquared), bottom, top);
    }
}
