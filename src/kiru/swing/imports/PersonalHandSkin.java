package kiru.swing.imports;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import kiru.swing.modules.PickaxeLibrary;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;

/** The animated tools use ordinary, fixed-size skin sprites on the item sheet. */
public final class PersonalHandSkin {
    private static final System.Logger LOG = System.getLogger("KiruHands");
    private static final String PREFIX = "kiru_library:textures/";
    private static final int SIZE = 64;
    private static volatile List<Identifier> hands = List.of();
    private static volatile byte[] skin;
    private static boolean loaded;
    private static Identifier observed;
    private static PlayerModelType model;
    private static long nextCheck;

    private static java.nio.file.Path cache() { return LocalPickaxeImports.folder().getParent().resolve("personal-hand.png"); }

    public static synchronized Map<String, byte[]> apply(Map<String, byte[]> resources) {
        var ids = new ArrayList<Identifier>();
        for (String id : resources.keySet()) {
            if (id.startsWith(PREFIX + "imports/") && id.endsWith("/cisailles_anim/item/main_minecraft.png")) {
                ids.add(Identifier.fromNamespaceAndPath("kiru_library", id.substring(PREFIX.length(), id.length() - 4)));
            }
        }
        hands = List.copyOf(ids);
        if (ids.isEmpty()) return resources;
        if (!loaded) {
            loaded = true;
            try {
                if (Files.isRegularFile(cache()) && Files.size(cache()) < 128 * 1024) {
                    byte[] bytes = Files.readAllBytes(cache());
                    try (var image = NativeImage.read(bytes)) {
                        if (image.getWidth() == SIZE && image.getHeight() == SIZE) skin = bytes;
                    }
                }
            } catch (Exception ignored) { }
        }
        if (skin == null) return resources;
        var result = new LinkedHashMap<>(resources);
        for (var id : ids) result.put(PREFIX + id.getPath() + ".png", skin);
        return Map.copyOf(result);
    }

    private static BufferedImage prepare(NativeImage pixels, boolean slim) {
        var image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        if (pixels.getWidth() != SIZE || pixels.getHeight() != SIZE) throw new IllegalArgumentException("Expected 64x64 skin");
        image.setRGB(0, 0, SIZE, SIZE, pixels.makePixelArray(), 0, SIZE);
        return HandSkinTexture.prepare(image, slim);
    }

    // Only touch verified, static, non-mipmapped sprites. Rebuild the guard pixels too.
    // Mods which change the atlas format will pick up the cached skin on the next normal reload.
    static int upload(TextureAtlas atlas, BufferedImage image) {
        var target = atlas.getTexture();
        if (target.isClosed() || target.getMipLevels() != 1) return 0;
        int count = 0;
        NativeImage tile = null;
        try {
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            for (var id : hands) {
                var sprite = atlas.getSprite(id);
                if (sprite == null || !sprite.contents().name().equals(id) || sprite.isAnimated()
                        || sprite.contents().width() != SIZE || sprite.contents().height() != SIZE) continue;
                int x = sprite.getX(), y = sprite.getY();
                int pad = Math.round(sprite.getU0() * target.getWidth(0)) - x;
                if (pad < 0 || pad > 16 || Math.round(sprite.getV0() * target.getHeight(0)) - y != pad) continue;
                int side = SIZE + 2 * pad;
                if (x < 0 || y < 0 || x + side > target.getWidth(0) || y + side > target.getHeight(0)) continue;
                if (tile == null || tile.getWidth() != side) {
                    if (tile != null) tile.close();
                    tile = new NativeImage(side, side, false);
                    for (int j = 0; j < side; j++) for (int i = 0; i < side; i++) {
                        tile.setPixel(i, j, image.getRGB(Math.clamp(i - pad, 0, SIZE - 1), Math.clamp(j - pad, 0, SIZE - 1)));
                    }
                }
                encoder.writeToTexture(target, tile, 0, 0, x, y);
                count++;
            }
        } finally {
            if (tile != null) tile.close();
        }
        return count;
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        if (hands.isEmpty() || mc.player == null || mc.gui.overlay() != null || PickaxeLibrary.reloading
                || System.nanoTime() < nextCheck) return;
        nextCheck = System.nanoTime() + 2_000_000_000L;
        try {
            var playerSkin = mc.player.getSkin();
            var id = playerSkin.body().texturePath();
            if (id.equals(observed) && playerSkin.model() == model) return;
            BufferedImage image;
            boolean slim = playerSkin.model() == PlayerModelType.SLIM;
            var texture = mc.getTextureManager().getTexture(id);
            if (texture instanceof DynamicTexture dynamic) {
                if (dynamic.getPixels() == null || dynamic.getPixels().isClosed()) return;
                image = prepare(dynamic.getPixels(), slim);
            } else {
                try (var contents = TextureContents.load(mc.getResourceManager(), id)) {
                    image = prepare(contents.image(), slim);
                }
            }
            var out = new ByteArrayOutputStream();
            ImageIO.write(image, "PNG", out);
            byte[] bytes = out.toByteArray();
            if (!Arrays.equals(skin, bytes)) {
                if (mc.getTextureManager().getTexture(TextureAtlas.LOCATION_ITEMS) instanceof TextureAtlas atlas) {
                    int updated = upload(atlas, image);
                    LOG.log(System.Logger.Level.INFO, "Updated " + updated + " hand sprites without reloading packs");
                }
                skin = bytes;
                Files.createDirectories(cache().getParent());
                Files.write(cache(), bytes);
            }
            observed = id;
            model = playerSkin.model();
        } catch (Exception failure) {
            LOG.log(System.Logger.Level.DEBUG, "Waiting for local skin texture", failure);
        }
    }

    private PersonalHandSkin() {}
}
