package kiru.swing.imports;

import java.nio.file.Files;
import java.util.Map;
import java.util.LinkedHashMap;
import java.io.ByteArrayOutputStream;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import kiru.swing.modules.PickaxeLibrary;

 
public final class PersonalHandSkin {
    private static volatile byte[] skin;
    private static boolean loaded;
    private static String observed = "";
    private static long nextCheck;
    private static boolean pending;
    private static java.nio.file.Path cache() { return LocalPickaxeImports.folder().getParent().resolve("personal-hand.png"); }
    public static synchronized Map<String, byte[]> apply(Map<String, byte[]> resources) {
        if (!loaded) {
            loaded = true;
            try { if (Files.isRegularFile(cache())) { byte[] bytes = Files.readAllBytes(cache()); if (ImageIO.read(new java.io.ByteArrayInputStream(bytes)) != null) { skin = bytes; } } }
            catch (Exception ignored) { }
        }
        if (skin == null) { return resources; }
        var result = new LinkedHashMap<>(resources);
        for (var id : resources.keySet()) {
            if (id.startsWith("kiru_library:textures/imports/") && id.endsWith("/cisailles_anim/item/main_minecraft.png")) { result.put(id, skin); }
        }
        return Map.copyOf(result);
    }
    public static void tick() {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.overlay() != null || PickaxeLibrary.reloading || System.nanoTime() < nextCheck) { return; }
        nextCheck = System.nanoTime() + 2_000_000_000L;
        try {
            var playerSkin = mc.player.getSkin();
            var id = playerSkin.body().texturePath();
            String key = id.toString() + ":" + playerSkin.model();
            if (!observed.equals(key)) {
                var texture = mc.getTextureManager().getTexture(id);
                BufferedImage image;
                if (texture instanceof DynamicTexture dynamic && dynamic.getPixels() != null && !dynamic.getPixels().isClosed()) {
                    var pixels = dynamic.getPixels();
                    image = new BufferedImage(pixels.getWidth(), pixels.getHeight(), BufferedImage.TYPE_INT_ARGB);
                    image.setRGB(0, 0, pixels.getWidth(), pixels.getHeight(), pixels.makePixelArray(), 0, pixels.getWidth());
                } else {
                    try (var contents = net.minecraft.client.renderer.texture.TextureContents.load(mc.getResourceManager(), id)) {
                        var pixels = contents.image();
                        image = new BufferedImage(pixels.getWidth(), pixels.getHeight(), BufferedImage.TYPE_INT_ARGB);
                        image.setRGB(0, 0, pixels.getWidth(), pixels.getHeight(), pixels.makePixelArray(), 0, pixels.getWidth());
                    }
                }
                image = HandSkinTexture.prepare(image, playerSkin.model() == net.minecraft.world.entity.player.PlayerModelType.SLIM);
                var out = new ByteArrayOutputStream(); ImageIO.write(image, "PNG", out); byte[] bytes = out.toByteArray();
                
                
                observed = key;
                if (!java.util.Arrays.equals(skin, bytes)) {
                    skin = bytes; loaded = true; pending = true;
                    Files.createDirectories(cache().getParent()); Files.write(cache(), bytes);
                }
            }
            if (pending && PickaxeLibrary.importedCount > 0) {
                pending = false;
                PickaxeLibrary.reloadImports(message -> System.getLogger("KiruHands").log(System.Logger.Level.INFO, "Personal hand skin: " + message));
            }
        } catch (Exception failure) {
            System.getLogger("KiruHands").log(System.Logger.Level.DEBUG, "Waiting for local skin texture", failure);
        }
    }
}
