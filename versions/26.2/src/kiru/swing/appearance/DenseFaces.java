package kiru.swing.appearance;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.resources.model.geometry.BakedQuad;

/** Replaced with the baked model at every resource reload. */
public final class DenseFaces extends SharedGeometry.Model<BakedQuad> {
    private final boolean translucent;
    private final SodiumItemBatch batch;

    public DenseFaces(ImmutableList<BakedQuad> faces) {
        super(faces);
        translucent = hasTranslucency(faces);
        batch = SodiumItemBatch.prepare(faces);
    }

    private static boolean hasTranslucency(ImmutableList<BakedQuad> faces) {
        for (BakedQuad face : faces) {
            if (face.materialInfo().itemRenderType().hasBlending()) return true;
        }
        return false;
    }

    public boolean translucent() { return translucent; }
    public SodiumItemBatch batch() { return batch; }
}
