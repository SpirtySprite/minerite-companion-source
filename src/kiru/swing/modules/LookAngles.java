package kiru.swing.modules;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class LookAngles {
    private static KeyMapping snap;
    public static void initialize(KeyMapping.Category category) {
        snap = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.look_angles", com.mojang.blaze3d.platform.InputConstants.KEY_K, category));
    }
    public static String binding() { return snap == null ? "K" : snap.getTranslatedKeyMessage().getString(); }
    public static void tick() {
        var mc = Minecraft.getInstance();
        while (snap != null && snap.consumeClick()) {
            if (!RemoteModules.allowed("angles") || !ModuleSettings.data.viewAnglesEnabled || mc.player == null || mc.gui.screen() != null) { continue; }
            if (!ModuleSettings.data.viewTarget.configured) { mc.gui.setScreen(new LookAnglesScreen()); }
            else { apply(); }
        }
    }
    public static void apply() {
        var mc = Minecraft.getInstance();
        if (!RemoteModules.allowed("angles") || mc.player == null || !ModuleSettings.data.viewTarget.configured) { return; }
        var target = ModuleSettings.data.viewTarget;
        target.sanitize();
        if (!target.configured) { return; }
        float yaw = (float) target.yaw, pitch = (float) target.pitch;
        mc.player.setYRot(yaw); mc.player.yRotO = yaw;
        mc.player.setXRot(pitch); mc.player.xRotO = pitch;
        mc.player.yHeadRot = yaw; mc.player.yHeadRotO = yaw;
    }
}
