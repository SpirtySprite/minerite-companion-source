package kiru.swing.hud;

import java.util.List;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;

public interface TabAccess {
    List<PlayerInfo> companion$players();
    Component companion$header();
    Component companion$footer();
}
