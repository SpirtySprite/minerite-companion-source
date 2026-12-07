package kiru.swing.front;

import kiru.swing.modules.RemoteModules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;

/** Chrome for the Minecraft-owned pages reached through the front menu. */
public final class MinecraftMenuStyle {
    public static boolean active() {
        var screen = Minecraft.getInstance().gui.screen();
        if (screen == null) return false;
        String namespace = screen.getClass().getPackageName();
        boolean child = namespace.startsWith("net.minecraft.client.gui.screens.options")
                || namespace.startsWith("net.minecraft.client.gui.screens.worldselection")
                || namespace.startsWith("net.minecraft.client.gui.screens.multiplayer")
                || namespace.startsWith("net.minecraft.client.gui.screens.packs")
                || screen instanceof ConfirmScreen || screen instanceof AlertScreen;
        return child && RemoteModules.allowed("frontmenus") && FrontSettings.get().enabled;
    }

    private MinecraftMenuStyle() {}
}
