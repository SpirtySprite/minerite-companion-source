package kiru.swing.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import kiru.swing.compat.NativeInput;

public final class AutoMining {
    private static KeyMapping toggle;
    private static KeyMapping mode;
    private static final AutoMiningState state = new AutoMiningState();
    private static Object sessionLevel;
    public static void initialize(KeyMapping.Category category) {
        toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.auto_mining", com.mojang.blaze3d.platform.InputConstants.KEY_J, category));
        mode = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.auto_sprint_mode", com.mojang.blaze3d.platform.InputConstants.KEY_LSHIFT, category));
    }
    public static String binding() { return toggle == null ? "J" : toggle.getTranslatedKeyMessage().getString(); }
    public static String modeBinding(){return mode==null?"Left Shift":mode.getTranslatedKeyMessage().getString();}
    private static boolean modeHeld(Minecraft mc){
        if(mode==null)return false;var key=KeyMappingHelper.getBoundKeyOf(mode);if(key.getValue()<0)return false;
        return key.getType()==InputConstants.Type.MOUSE?NativeInput.mouseButton(mc.getWindow().handle(),key.getValue())==1:kiru.swing.compat.NativeInput.keyDown(mc.getWindow(),key.getValue());
    }
    private static boolean allowed(Minecraft mc) {
        return RemoteModules.allowed("auto") && ModuleSettings.data.autoMiningEnabled && mc.player != null && mc.level != null && mc.player.isAlive() && !mc.player.isSpectator()
                && mc.gui.screen() == null && !mc.isPaused();
    }
    public static boolean active() {
        var mc = Minecraft.getInstance();
        return state.active && sessionLevel == mc.level && allowed(mc);
    }
    public static void tick() {
        var mc = Minecraft.getInstance();
        boolean shift = modeHeld(mc);
        if (state.active && (!allowed(mc) || sessionLevel != mc.level)) { stop(); }
        while (toggle != null && toggle.consumeClick()) {
            if (!allowed(mc) || !mc.isWindowActive()) { continue; }
            if (state.active) { stop(); notify(mc, "Auto mining off"); }
            else {
                var settings = ModuleSettings.data.autoMining;
                if (!settings.forward && !settings.mine) { notify(mc, "Enable movement or mining in Kiru modules"); continue; }
                state.start(shift); sessionLevel = mc.level;
                var target = settings.target; target.sanitize();
                if (settings.applyAngles && target.configured) {
                    float yaw = (float) target.yaw, pitch = (float) target.pitch;
                    mc.player.setYRot(yaw); mc.player.yRotO = yaw;
                    mc.player.setXRot(pitch); mc.player.xRotO = pitch;
                    mc.player.yHeadRot = yaw; mc.player.yHeadRotO = yaw;
                }
                notify(mc, "Auto mining on · walking · Left Shift switches sprint");
            }
        }
        boolean oldSprint = state.sprint;
        if (mc.isWindowActive()) { state.tick(allowed(mc), shift); }
        if (active() && ModuleSettings.data.autoMining.forward && !state.sprint) { mc.player.setSprinting(false); }
        if (active() && oldSprint != state.sprint) { notify(mc, state.sprint ? "Auto movement · sprint" : "Auto movement · walk"); }
    }
    public static void stop() {
        var mc = Minecraft.getInstance();
        if (state.active && mc.player != null) { mc.player.setSprinting(false); }
        state.stop(); sessionLevel = null;
    }

    public static boolean input(KeyMapping key, boolean physical) {
        if (!active()) { return physical; }
        var mc = Minecraft.getInstance();
        var settings = ModuleSettings.data.autoMining;
        if (settings.mine && key == mc.options.keyAttack) { return true; }
        if (settings.forward && key == mc.options.keyUp) { return true; }
        if (settings.forward && key == mc.options.keySprint) { return state.sprint; }
        if (settings.forward && key == mc.options.keyShift) {
            var bound = KeyMappingHelper.getBoundKeyOf(key);
            if (mode != null && bound.getValue() >= 0 && bound.equals(KeyMappingHelper.getBoundKeyOf(mode))) { return false; }
        }
        return physical;
    }
    private static void notify(Minecraft mc, String text) { mc.gui.hud.setOverlayMessage(kiru.swing.i18n.FrenchUI.component(text), false); }
}
