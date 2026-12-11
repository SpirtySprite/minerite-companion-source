package kiru.swing.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;

public final class NativeSearch {
    public static boolean shortcut(Screen screen, KeyEvent key, EditBox search) {
        if (search == null || !search.visible || !search.active || !key.hasControlDown()
            || key.key() != InputConstants.KEY_F || kiru.swing.web.WebUi.active(screen)) return false;
        screen.setFocused(search);
        search.moveCursorToEnd(false);
        search.setHighlightPos(0);
        return true;
    }
    private NativeSearch() {}
}
