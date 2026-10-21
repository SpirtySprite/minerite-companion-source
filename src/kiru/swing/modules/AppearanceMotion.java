package kiru.swing.modules;

import kiru.swing.ChopMotion;
import kiru.swing.MineriteCompanion;
import net.minecraft.world.item.ItemStack;

public final class AppearanceMotion {
    public static boolean custom(ItemStack stack) {
        var settings = ModuleSettings.data.appearance;
        if (!RemoteModules.allowed("studio") || !settings.enabled || !PickaxeLibrary.pickaxe(stack) || settings.style.equals("Existing")) { return MineriteCompanion.applies(stack); }
        return !settings.style.equals("Vanilla");
    }
    public static ChopMotion.Frame motion(float progress, int sign) {
        var settings = ModuleSettings.data.appearance;
        String style = settings.enabled ? settings.style : "Existing";
        double strength = style.equals("Existing") ? MineriteCompanion.strength() * (settings.enabled ? settings.swing : 1) : settings.swing;
        var frame=SwingProfiles.sample(style, progress, sign, strength);
        if(!RemoteModules.allowed("studio")||!settings.enabled)return frame;
        return new ChopMotion.Frame(frame.x()*settings.swingTravel,frame.y()*settings.swingTravel,frame.z()*settings.swingTravel,
            frame.pitch()*settings.swingPitch,frame.yaw()*settings.swingYaw,frame.roll()*settings.swingRoll);
    }
}
