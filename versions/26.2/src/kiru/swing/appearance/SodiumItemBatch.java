package kiru.swing.appearance;

import com.google.common.collect.ImmutableList;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.IdentityHashMap;
import kiru.swing.mixin.DensePoseAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.util.LightCoordsUtil;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/**
 * Batch the main pass of unmodified, single-render-type items. Sodium normally reserves
 * memory and converts the target format for every four vertices. Here it receives
 * consecutive quads in the same order, in its standard 36-byte entity format.
 */
public final class SodiumItemBatch {
    private static final int STRIDE = 36;
    private static final int CHUNK = 128;
    private static final Bindings API = Bindings.open();
    private static final ThreadLocal<Scratch> LOCAL = ThreadLocal.withInitial(Scratch::new);
    private static final class Scratch {
        final ByteBuffer buffer = ByteBuffer.allocateDirect(CHUNK * 4 * STRIDE).order(ByteOrder.nativeOrder());
        int[] normals = new int[64];
    }

    private final ImmutableList<BakedQuad> faces;
    private final RenderType type;
    private final boolean uniform;
    private final int[] normals;
    private final int[] normalIndex;
    private final TextureAtlasSprite[] sprites;

    private SodiumItemBatch(ImmutableList<BakedQuad> faces, RenderType type, boolean uniform,
                            int[] normals, int[] normalIndex, TextureAtlasSprite[] sprites) {
        this.faces = faces;
        this.type = type;
        this.uniform = uniform;
        this.normals = normals;
        this.normalIndex = normalIndex;
        this.sprites = sprites;
    }

    public RenderType type() { return type; }

    static SodiumItemBatch prepare(ImmutableList<BakedQuad> faces) {
        if (API == null || faces.isEmpty() || faces.size() > 32768) return null;
        var first = faces.getFirst().materialInfo();
        RenderType type = first.itemRenderType();
        if (!type.canConsolidateConsecutiveGeometry()
                || (type.format() != DefaultVertexFormat.ENTITY && type.format() != DefaultVertexFormat.BLOCK)) return null;
        var ids = new Int2IntOpenHashMap();
        ids.defaultReturnValue(-1);
        var palette = new IntArrayList();
        var sprites = new IdentityHashMap<TextureAtlasSprite, Boolean>();
        int[] indices = new int[faces.size()];
        boolean uniform = true;
        for (int i = 0; i < faces.size(); i++) {
            var face = faces.get(i);
            var info = face.materialInfo();
            if (info.itemRenderType() != type) return null;
            uniform &= info.tintIndex() == first.tintIndex() && info.lightEmission() == first.lightEmission();
            if (info.sprite() != null) sprites.put(info.sprite(), Boolean.TRUE);
            // The supported Sodium version stores one packed normal per baked quad.
            int normal;
            try {
                normal = (int) API.normal.invokeExact(face, 0);
            } catch (Throwable problem) {
                if (problem instanceof Error error) throw error;
                return null;
            }
            int index = ids.get(normal);
            if (index < 0) {
                index = palette.size();
                ids.put(normal, index);
                palette.add(normal);
            }
            indices[i] = index;
        }
        return new SodiumItemBatch(faces, type, uniform, palette.toIntArray(), indices,
                sprites.keySet().toArray(TextureAtlasSprite[]::new));
    }

    public boolean write(VertexConsumer target, ItemFeatureRenderer.Submit submit) {
        if (target.getClass() != BufferBuilder.class) return false;
        try {
            Object writer = API.tryWriter.invokeExact(target);
            if (writer == null) return false;
            var scratch = LOCAL.get();
            if (scratch.normals.length < normals.length) scratch.normals = new int[normals.length];
            var pose = submit.pose();
            boolean trusted = ((DensePoseAccessor) (Object) pose).vector$trustedNormals();
            for (int i = 0; i < normals.length; i++) {
                scratch.normals[i] = (int) API.transform.invokeExact(pose.normal(), trusted, normals[i]);
            }
            var first = faces.getFirst().materialInfo();
            int light = LightCoordsUtil.lightCoordsWithEmission(submit.lightCoords(), first.lightEmission());
            int color = color(submit.tintLayers(), first.tintIndex());
            try (var stack = MemoryStack.stackPush()) {
                long base = MemoryUtil.memAddress(scratch.buffer);
                for (int from = 0; from < faces.size(); from += CHUNK) {
                    int end = Math.min(faces.size(), from + CHUNK);
                    encode(scratch, submit, light, color, from, end);
                    API.push.invokeExact(writer, stack, base, (end - from) * 4, DefaultVertexFormat.ENTITY);
                }
            }
            for (var sprite : sprites) API.markActive.invokeExact(sprite);
            return true;
        } catch (Throwable problem) {
            // A partial upload must never be followed by a second draw of the same model.
            if (problem instanceof Error error) throw error;
            throw new IllegalStateException("Could not submit item vertices", problem);
        }
    }

    private static int color(int[] tints, int index) {
        if (index < 0 || index >= tints.length) return -1;
        return Integer.reverseBytes(Integer.rotateLeft(tints[index], 8));
    }

    private void encode(Scratch scratch, ItemFeatureRenderer.Submit submit, int light, int color, int first, int end) {
        ByteBuffer data = scratch.buffer;
        Matrix4f m = submit.pose().pose();
        int overlay = submit.overlayCoords();
        int offset = 0;
        for (int i = first; i < end; i++) {
            var face = faces.get(i);
            int normal = scratch.normals[normalIndex[i]];
            if (!uniform) {
                var info = face.materialInfo();
                light = LightCoordsUtil.lightCoordsWithEmission(submit.lightCoords(), info.lightEmission());
                color = color(submit.tintLayers(), info.tintIndex());
            }
            for (int v = 0; v < 4; v++) {
                var p = face.position(v);
                float x = p.x(), y = p.y(), z = p.z();
                long uv = face.packedUV(v);
                // Preserve MatrixHelper's rounding order, including for mirrored poses.
                data.putFloat(offset, m.m00()*x + (m.m10()*y + (m.m20()*z + m.m30())));
                data.putFloat(offset + 4, m.m01()*x + (m.m11()*y + (m.m21()*z + m.m31())));
                data.putFloat(offset + 8, m.m02()*x + (m.m12()*y + (m.m22()*z + m.m32())));
                data.putInt(offset + 12, color);
                data.putFloat(offset + 16, UVPair.unpackU(uv));
                data.putFloat(offset + 20, UVPair.unpackV(uv));
                data.putInt(offset + 24, overlay);
                data.putInt(offset + 28, light);
                data.putInt(offset + 32, normal);
                offset += STRIDE;
            }
        }
    }

    /** Resolve optional APIs once, keeping the base client independent of Sodium. */
    private record Bindings(MethodHandle normal, MethodHandle transform, MethodHandle tryWriter,
                            MethodHandle push, MethodHandle markActive) {
        private static Bindings open() {
            var loader = FabricLoader.getInstance();
            if (!Boolean.parseBoolean(System.getProperty("vector.denseItemBatch", "true"))
                    || loader.isModLoaded("iris") || loader.isModLoaded("canvas")
                    || loader.getModContainer("sodium").filter(mod ->
                        mod.getMetadata().getVersion().getFriendlyString().equals("0.9.4+mc26.2")).isEmpty()
                    || DefaultVertexFormat.ENTITY.getVertexSize() != STRIDE) return null;
            try {
                var methods = MethodHandles.publicLookup();
                String base = "net.caffeinemc.mods.sodium.";
                var view = Class.forName(base + "client.model.quad.ModelQuadView");
                var writer = Class.forName(base + "api.vertex.buffer.VertexBufferWriter");
                var matrix = Class.forName(base + "api.math.MatrixHelper");
                var sprites = Class.forName(base + "api.texture.SpriteUtil");
                if (!view.isAssignableFrom(BakedQuad.class) || !writer.isAssignableFrom(BufferBuilder.class)) return null;
                return new Bindings(
                    methods.findVirtual(view, "sodium$getAccurateNormal", MethodType.methodType(int.class, int.class))
                        .asType(MethodType.methodType(int.class, BakedQuad.class, int.class)),
                    methods.findStatic(matrix, "transformNormal", MethodType.methodType(int.class, Matrix3f.class, boolean.class, int.class)),
                    methods.findStatic(writer, "tryOf", MethodType.methodType(writer, VertexConsumer.class))
                        .asType(MethodType.methodType(Object.class, VertexConsumer.class)),
                    methods.findVirtual(writer, "sodium$push", MethodType.methodType(void.class, MemoryStack.class, long.class, int.class, VertexFormat.class))
                        .asType(MethodType.methodType(void.class, Object.class, MemoryStack.class, long.class, int.class, VertexFormat.class)),
                    methods.findVirtual(sprites, "markSpriteActive", MethodType.methodType(void.class, TextureAtlasSprite.class))
                        .bindTo(sprites.getField("INSTANCE").get(null)));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException incompatible) {
                System.getLogger("Vector").log(System.Logger.Level.DEBUG, "Using standard item submission", incompatible);
                return null;
            }
        }
    }
}
