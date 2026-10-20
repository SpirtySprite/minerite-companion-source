package kiru.swing.hud;

import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

public final class CommandSkin {
    public static boolean active() {
        var mc = Minecraft.getInstance();
        return mc != null && mc.gui != null && mc.gui.screen() instanceof ChatScreen && kiru.swing.modules.RemoteModules.chat() && ModuleSettings.data.chatStyle.commandSuggestions;
    }
}
