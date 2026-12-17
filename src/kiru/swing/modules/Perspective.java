package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class Perspective {
    public static final String NAME = "key.vector.perspective";
    private static final PerspectiveOrbit orbit = new PerspectiveOrbit();
    private static KeyMapping key;

    public static void initialize(KeyMapping.Category category) {
        key = KeyMappingHelper.registerKeyMapping(new KeyMapping(NAME, InputConstants.KEY_LALT, category));
    }

    public static String binding() {
        if (key == null) return "Alt gauche";
        return key.isUnbound() ? "Sans touche" : key.getTranslatedKeyMessage().getString();
    }

    public static PerspectiveSettings settings() { return ModuleSettings.data.perspective; }

    public static void enabled(boolean value) {
        settings().enabled = value;
        if (!value) update();
        ModuleSettings.save();
    }

    /** Called before the accumulated mouse delta can turn the local player. */
    public static void update() {
        boolean down = key != null && key.isDown() && !key.isUnbound();
        if (!down && !orbit.active()) {
            orbit.released();
            return;
        }
        var mc = Minecraft.getInstance();
        var player = mc.player;
        boolean available = settings().enabled && player != null && mc.level != null
            && mc.gui.screen() == null && mc.isWindowActive() && mc.mouseHandler.isMouseGrabbed()
            && !mc.isPaused() && player.isAlive() && !player.isSleeping()
            && player == mc.getCameraEntity() && RemoteModules.allowed("perspective");
        var current = mc.options.getCameraType();
        var next = orbit.update(down, available, player, mc.level, current,
            available ? player.getYRot() : 0, available ? player.getXRot() : 0);
        if (current != next) {
            mc.options.setCameraType(next);
            if (current.isFirstPerson() != next.isFirstPerson()) {
                mc.gameRenderer.checkEntityPostEffect(next.isFirstPerson() ? mc.getCameraEntity() : null);
            }
        }
    }

    public static void tick() {
        if (key != null) while (key.consumeClick()) { /* Hold only. */ }
        if (orbit.active()) update();
    }

    public static boolean turn(double x, double y) {
        if (!orbit.active()) return false;
        orbit.move(x, y, settings());
        return true;
    }

    private static boolean owns(Camera camera) {
        if (!orbit.active()) return false;
        var mc = Minecraft.getInstance();
        return camera == mc.gameRenderer.mainCamera() && camera.entity() == mc.player
            && orbit.controls(mc.player, mc.level, mc.options.getCameraType());
    }

    public static float yaw(Camera camera, float original) { return owns(camera) ? orbit.yaw() : original; }
    public static float pitch(Camera camera, float original) { return owns(camera) ? orbit.pitch() : original; }
    public static PerspectiveSettings activeSettings(Camera camera) { return owns(camera) ? settings() : null; }

    private Perspective() {}
}
