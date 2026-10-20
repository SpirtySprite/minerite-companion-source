package kiru.swing.hud;

import kiru.swing.modules.ModuleSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

public final class CommandSkin {
    public static boolean active() {
        var mc = Minecraft.getInstance();
        return mc != null && mc.gui != null && mc.gui.screen() instanceof ChatScreen && ModuleSettings.data.chatStyle.enabled && ModuleSettings.data.chatStyle.commandSuggestions;
    }
}
