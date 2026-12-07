package kiru.swing.cosmetics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class CatalogFittingRoom {
    // Layer submission is deferred. Bind immutable samples to the exact preview avatar, never the world player.
    private static final Map<AvatarRenderState, List<LocalCosmetics.Frame>> previews = new WeakHashMap<>();
    private final Map<CosmeticAsset, CosmeticAsset.Bounds> bounds = new HashMap<>();
    private CosmeticAsset shownWing;
    private CosmeticAnimator wingAnimator;
    private double started = Double.NEGATIVE_INFINITY;

    static List<LocalCosmetics.Frame> frames(AvatarRenderState state) { return previews.get(state); }

    void select() { started = Double.NEGATIVE_INFINITY; }

    void replay() {
        if (shownWing != null && shownWing.duration("flourish") > 0) started = LocalCosmetics.clock();
    }

    void render(GuiGraphicsExtractor g, int x, int y, int width, int height, boolean back,
                float rotation, CosmeticCatalog.Piece candidate) {
        var client = Minecraft.getInstance();
        if (client.player == null || width < 4 || height < 4) return;
        var renderer = client.getEntityRenderDispatcher().getRenderer(client.player);
        if (!(renderer.createRenderState(client.player, 1) instanceof AvatarRenderState state)) return;
        state.bodyRot = (back ? 0 : 180) + rotation;
        state.yRot = 0;
        state.xRot = 0;
        state.walkAnimationSpeed = 0;
        double now = LocalCosmetics.clock();
        var outfit = LocalCosmetics.settings();
        var frames = new ArrayList<LocalCosmetics.Frame>();
        float top = state.boundingBoxHeight, bottom = 0, radius = .65f;
        var currentWing = LocalCosmetics.asset(CosmeticCatalog.previewId(CosmeticCatalog.Category.WINGS, outfit, candidate));
        if (currentWing != shownWing) {
            shownWing = currentWing;
            wingAnimator = currentWing == null ? null : new CosmeticAnimator(currentWing.mesh());
            select();
        }
        for (var category : CosmeticCatalog.Category.values()) {
            String id = CosmeticCatalog.previewId(category, outfit, candidate);
            if (id == null) continue;
            var asset = LocalCosmetics.asset(id);
            if (asset == null) continue;
            boolean wing = category == CosmeticCatalog.Category.WINGS;
            boolean companion = category == CosmeticCatalog.Category.PETS;
            float size = asset.scale() * (wing || companion ? (float) outfit.size : 1);
            float[] pose;
            if (wing) {
                double position = now - started;
                boolean signature = position >= 0 && position < asset.duration("flourish");
                pose = wingAnimator.sample(id + (signature ? ".flourish" : ".open_idle"),
                    signature ? position : now, now, !signature);
            } else {
                pose = asset.mesh().sample(id + ".idle", now, true);
            }
            frames.add(new LocalCosmetics.Frame(asset.mesh(), pose, asset.texture(), asset.x(), asset.y(),
                asset.z(), size, asset.anchor()));
            if (wing || companion || category == CosmeticCatalog.Category.HATS) {
                var extent = bounds.computeIfAbsent(asset, key -> wing ? key.bounds("open_idle", "flourish") : key.bounds("idle"));
                top = Math.max(top, asset.y() / 16 + extent.top() * size);
                bottom = Math.min(bottom, asset.y() / 16 + extent.bottom() * size);
                radius = Math.max(radius, (float) Math.hypot(asset.x(), asset.z()) / 16 + extent.radius() * size);
            }
        }
        previews.put(state, frames);
        int scale = Math.max(1, (int) Math.min(height * .92f / (top - bottom), width * .94f / (2 * radius)));
        g.entity(state, scale, new Vector3f(0,(top+bottom)/2,0), new Quaternionf().rotateZ((float)Math.PI),
            new Quaternionf(), x, y, x + width, y + height);
    }
}
