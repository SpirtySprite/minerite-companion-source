package kiru.swing.modules;

import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class ModuleHub {
    private static KeyMapping hub;
    public static KeyMapping wheel;
    public static void initialize() {
        kiru.swing.craft.CraftingTracker.initialize();
        ModuleSettings.load(); RarityOutlines.initialize(); PickaxeLibrary.initialize();
        kiru.swing.cosmetics.LocalCosmetics.initialize();
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("kiru", "modules"));
        hub = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.module_hub", com.mojang.blaze3d.platform.InputConstants.KEY_RSHIFT, category));
        wheel = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.kiru.command_wheel", com.mojang.blaze3d.platform.InputConstants.KEY_GRAVE, category));
        LookAngles.initialize(category);
        kiru.swing.weapons.ButterflyKnife.initialize(category);
        SmoothZoom.initialize(category);
        AutoTnt.initialize(category);AutoMining.initialize(category);SmartMining.initialize(category);CameraLock.initialize(category);
        BlockOverlay.initialize(category);
        kiru.swing.hud.UtilityHud.initialize(category);


    }
    public static void tick() {
        kiru.swing.hud.MiningRateHud.tick();
        kiru.swing.modules.RemoteModules.enforce();
        kiru.swing.addons.AddonManager.tick();
        kiru.swing.ui.FirstLaunch.tick();
        kiru.swing.update.AutoUpdater.tick();
        kiru.swing.addons.NativeAddonManager.tick();
        kiru.swing.craft.CraftingTracker.tick();
        BlockOverlay.tick();
        NoelCalendar.tick();

        CosmeticsBridge.tick();
        kiru.swing.cosmetics.LocalCosmetics.tick();
        PickaxeLibrary.tick();
        kiru.swing.weapons.ButterflyKnife.tick();
        kiru.swing.imports.PersonalHandSkin.tick();
        LookAngles.tick();
        var mc = Minecraft.getInstance();
        while (hub != null && hub.consumeClick()) { if (mc.player != null && mc.gui.screen() == null) { mc.gui.setScreen(new HubScreen()); } }
        while (wheel != null && wheel.consumeClick()) { if (mc.player != null && mc.gui.screen() == null && kiru.swing.modules.RemoteModules.allowed("wheel") && ModuleSettings.data.commandWheel) { mc.gui.setScreen(new CommandWheelScreen()); } }
    }
    public static boolean wheelHeld() {
        var key = KeyMappingHelper.getBoundKeyOf(wheel);
        var mc = Minecraft.getInstance();
        if (key.getType() == com.mojang.blaze3d.platform.InputConstants.Type.MOUSE) {
            return kiru.swing.compat.NativeInput.mouseButton(mc.getWindow().handle(), key.getValue()) == 1;
        }
        return kiru.swing.compat.NativeInput.keyDown(mc.getWindow(), key.getValue());
    }
    public static boolean hubKey(net.minecraft.client.input.KeyEvent event) { return hub != null && hub.matches(event); }
}
