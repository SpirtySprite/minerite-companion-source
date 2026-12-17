package kiru.swing.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import kiru.swing.cosmetics.CosmeticMesh;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** The inventory, hand and fitting room all use the same animated asset. */
public final class PrismPickaxes implements SpecialModelRenderer<PrismPickaxes.Frame> {
    private static final PrismPickaxes RENDERER = new PrismPickaxes();
    private static final Map<Identifier,Optional<Asset>> loaded = new HashMap<>();
    private record Asset(CosmeticMesh mesh, Identifier texture, String idle, float[] rest) {}
    record Frame(Asset asset, float[] pose, ItemDisplayContext context) {}

    static String name(Identifier id) {
        if (id == null || !id.getNamespace().equals("kiru_library")) return null;
        return switch (id.getPath()) {
            case "skins/hanami_pickaxe", "skins/elytrae_pickaxe", "skins/polar_pickaxe",
                 "skins/umbra_pickaxe", "skins/glacier_pickaxe" -> id.getPath().substring(6);
            default -> null;
        };
    }

    private static Optional<Asset> load(Identifier id) {
        String key = name(id);
        String root = "pickaxes/" + key + "/";
        try (var in = PrismPickaxes.class.getResourceAsStream("/assets/kiru/" + root + "model.mesh")) {
            var mesh = CosmeticMesh.read(in);
            String idle = key + ".idle";
            return Optional.of(new Asset(mesh, Identifier.fromNamespaceAndPath("kiru", root + "materials.png"),
                idle, mesh.sample(idle, 0, false)));
        } catch (IOException error) {
            System.getLogger("PrismPickaxes").log(System.Logger.Level.ERROR, "Missing mesh " + id, error);
            return Optional.empty();
        }
    }

    public static boolean append(ItemStackRenderState state, ItemDisplayContext context, Identifier model) {
        if (name(model) == null) return false;
        var asset = loaded.computeIfAbsent(model, PrismPickaxes::load).orElse(null);
        if (asset == null) return false;
        var mc = Minecraft.getInstance();
        boolean moving = context != ItemDisplayContext.GUI && mc.player != null && ModuleSettings.data.appearance.authoredAnimation;
        double time = moving ? (mc.player.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)) / 20d : 0;
        var pose = moving ? asset.mesh.sample(asset.idle, time, true) : asset.rest;
        var layer = state.newLayer();
        layer.setUsesBlockLight(false);
        layer.setExtents(() -> new Vector3fc[]{new Vector3f(0,0,0), new Vector3f(1,1,1)});
        layer.setupSpecialModel(RENDERER, new Frame(asset, pose, context));
        state.appendModelIdentityElement(model);
        if (moving) state.setAnimated();
        return true;
    }

    @Override public void submit(Frame frame, PoseStack poses, SubmitNodeCollector collector, int light, int overlay, boolean foil, int outline) {
        var ctx = frame.context;
        poses.pushPose();
        try {
            poses.translate(.5f,.5f,.5f);
            int side = ctx.leftHand() ? -1 : 1;
            float size;
            if (ctx.firstPerson()) {
                // Match the native handheld YZ plane. The handle is centred two model units below the origin.
                poses.translate(.09f*side,.1375f,-.04f);
                poses.mulPose(Axis.XP.rotationDegrees(5));
                poses.mulPose(Axis.YP.rotationDegrees(90*side));
                size = .54f;
            } else if (ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND) {
                // The arm layer anchors items at the end of the sleeve. Move into the
                // palm before pitching the head, then bring the wrapped grip to that pivot.
                size = .68f;
                poses.translate(0,0,2.125f/16);
                poses.mulPose(Axis.XP.rotationDegrees(8));
                poses.mulPose(Axis.YP.rotationDegrees(90*side));
                poses.translate(0,2*size/16,0);
            } else {
                poses.mulPose(Axis.XP.rotationDegrees(8));
                poses.mulPose(Axis.YP.rotationDegrees(-16));
                poses.mulPose(Axis.ZP.rotationDegrees(-32));
                poses.translate(0,-.067f,0);
                size = .47f;
            }
            poses.scale(size,size,size);
            frame.asset.mesh.submit(frame.pose,poses,collector,frame.asset.texture,light,overlay,false);
        } finally { poses.popPose(); }
    }

    @Override public Frame extractArgument(ItemStack stack) { return null; }
    @Override public void getExtents(Consumer<Vector3fc> out) {
        out.accept(new Vector3f(0,0,0));
        out.accept(new Vector3f(1,1,1));
    }
    private PrismPickaxes() {}
}
